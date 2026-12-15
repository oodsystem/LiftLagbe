package com.liftlagbe.auth.controller;

import com.liftlagbe.auth.dto.ApprovalRequest;
import com.liftlagbe.auth.dto.AuthResponse;
import com.liftlagbe.auth.dto.LoginRequest;
import com.liftlagbe.auth.dto.RefreshTokenRequest;
import com.liftlagbe.auth.dto.RegistrationRequest;
import com.liftlagbe.auth.dto.UserResponse;
import com.liftlagbe.auth.dto.VehicleUpdateRequest;
import com.liftlagbe.auth.exception.ResourceConflictException;
import com.liftlagbe.auth.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegistrationRequest request) {
        AuthResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response.user());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(userService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        userService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(userService.getProfile(userId));
    }

    @PatchMapping("/users/{userId}/vehicle")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateVehicle(
            @PathVariable UUID userId,
            @Valid @RequestBody VehicleUpdateRequest request,
            Authentication authentication
    ) {
        UUID authenticatedUserId = (UUID) authentication.getPrincipal();
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !authenticatedUserId.equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(userService.updateVehicle(userId, request));
    }

    @GetMapping("/admin/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> pendingUsers() {
        return ResponseEntity.ok(userService.getPendingUsers());
    }

    @GetMapping("/admin/approved")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> approvedUsers() {
        return ResponseEntity.ok(userService.getApprovedUsers());
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> allUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PatchMapping("/admin/users/{userId}/block")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> blockUser(
            @PathVariable UUID userId,
            Authentication authentication
    ) {
        UUID authenticatedUserId = (UUID) authentication.getPrincipal();
        if (userId.equals(authenticatedUserId)) {
            throw new ResourceConflictException("You cannot block your own admin account");
        }
        return ResponseEntity.ok(userService.setBlocked(userId, true));
    }

    @PatchMapping("/admin/users/{userId}/unblock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> unblockUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(userService.setBlocked(userId, false));
    }

    @PatchMapping("/admin/users/{userId}/approval")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateApproval(
            @PathVariable UUID userId,
            @Valid @RequestBody ApprovalRequest request
    ) {
        return ResponseEntity.ok(userService.updateApproval(userId, request));
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
