package com.liftlagbe.auth.service;

import com.liftlagbe.auth.domain.ApprovalStatus;
import com.liftlagbe.auth.domain.RefreshToken;
import com.liftlagbe.auth.domain.User;
import com.liftlagbe.auth.domain.UserRole;
import com.liftlagbe.auth.dto.ApprovalRequest;
import com.liftlagbe.auth.dto.AuthResponse;
import com.liftlagbe.auth.dto.LoginRequest;
import com.liftlagbe.auth.dto.RegistrationRequest;
import com.liftlagbe.auth.dto.UserResponse;
import com.liftlagbe.auth.dto.VehicleUpdateRequest;
import com.liftlagbe.auth.exception.AccountBlockedException;
import com.liftlagbe.auth.exception.AccountPendingException;
import com.liftlagbe.auth.exception.ResourceConflictException;
import com.liftlagbe.auth.exception.ResourceNotFoundException;
import com.liftlagbe.auth.repository.RefreshTokenRepository;
import com.liftlagbe.auth.repository.UserRepository;
import com.liftlagbe.auth.security.JwtService;
import com.liftlagbe.auth.security.NidEncryption;
import com.liftlagbe.auth.security.RefreshTokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.time.Instant;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final NidEncryption nidEncryption;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final RefreshTokenRepository refreshTokenRepository;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            NidEncryption nidEncryption,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.nidEncryption = nidEncryption;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public AuthResponse register(RegistrationRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResourceConflictException("Email is already registered");
        }

        Set<UserRole> roles = EnumSet.noneOf(UserRole.class);
        roles.addAll(request.requestedRoles());
        roles.remove(UserRole.ADMIN);
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("At least one non-admin role must be requested");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setNidEncrypted(nidEncryption.encrypt(request.nid().trim()));
        user.setGender(request.gender());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setApprovalStatus(ApprovalStatus.PENDING);
        user.setRoles(roles);

        if (roles.contains(UserRole.DRIVER)) {
            if (request.vehicleModel() == null || request.vehicleModel().isBlank()
                    || request.vehicleRegistrationNumber() == null
                    || request.vehicleRegistrationNumber().isBlank()) {
                throw new IllegalArgumentException("Drivers must provide vehicle model and registration number");
            }
            user.setVehicleModel(request.vehicleModel().trim());
            user.setVehicleRegistrationNumber(request.vehicleRegistrationNumber().trim());
            user.setVehicleDetails(request.vehicleDetails() == null ? null : request.vehicleDetails().trim());
        }

        User saved = userRepository.save(user);
        return new AuthResponse(null, null, toResponse(saved));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }
        if (user.getApprovalStatus() == ApprovalStatus.PENDING) {
            throw new AccountPendingException("Account approval is pending");
        }
        if (user.getApprovalStatus() == ApprovalStatus.REJECTED) {
            throw new AccountPendingException("Account registration was rejected");
        }
        if (user.isBlocked()) {
            throw new AccountBlockedException("This account has been blocked");
        }
        return new AuthResponse(
                jwtService.generateToken(user),
                refreshTokenService.issue(user),
                toResponse(user)
        );
    }

    @Transactional(noRollbackFor = AccountPendingException.class)
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshTokenService.RotatedToken rotated = refreshTokenService.rotate(rawRefreshToken);
        User user = rotated.user();
        if (user.isBlocked()) {
            refreshTokenService.revoke(rotated.refreshToken());
            throw new AccountBlockedException("This account has been blocked");
        }
        if (user.getApprovalStatus() != ApprovalStatus.APPROVED) {
            refreshTokenService.revoke(rotated.refreshToken());
            throw new AccountPendingException("Account is not approved");
        }
        return new AuthResponse(jwtService.generateToken(user), rotated.refreshToken(), toResponse(user));
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(UUID userId) {
        User user = findUser(userId);
        if (user.isBlocked()) {
            throw new AccountBlockedException("This account has been blocked");
        }
        return toResponse(user);
    }

    @Transactional
    public UserResponse setBlocked(UUID userId, boolean blocked) {
        User user = findUser(userId);
        user.setBlocked(blocked);
        if (blocked) {
            refreshTokenRepository.findAllByUser_IdAndRevokedAtIsNull(userId)
                    .forEach(refreshToken -> refreshToken.revoke(Instant.now()));
        }
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateVehicle(UUID userId, VehicleUpdateRequest request) {
        User user = findUser(userId);
        if (!user.getRoles().contains(UserRole.DRIVER)) {
            throw new IllegalArgumentException("Only users with the DRIVER role can update vehicle information");
        }
        user.setVehicleModel(request.vehicleModel().trim());
        user.setVehicleRegistrationNumber(request.vehicleRegistrationNumber().trim());
        user.setVehicleDetails(request.vehicleDetails() == null ? null : request.vehicleDetails().trim());
        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateApproval(UUID userId, ApprovalRequest request) {
        User user = findUser(userId);
        if (request.status() == ApprovalStatus.PENDING) {
            throw new IllegalArgumentException("Pending is not a valid approval decision");
        }
        user.setApprovalStatus(request.status());
        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getPendingUsers() {
        return userRepository.findByApprovalStatus(ApprovalStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getApprovedUsers() {
        return userRepository.findByApprovalStatus(ApprovalStatus.APPROVED)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private User findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                nidEncryption.mask(user.getNidEncrypted()),
                user.getEmail(),
                user.getGender(),
                user.getApprovalStatus(),
                user.isBlocked(),
                Set.copyOf(user.getRoles()),
                user.getVehicleModel(),
                user.getVehicleRegistrationNumber(),
                user.getVehicleDetails()
        );
    }
}
