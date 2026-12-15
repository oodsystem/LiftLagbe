package com.liftlagbe.ride.controller;

import com.liftlagbe.ride.dto.AvailabilityRequest;
import com.liftlagbe.ride.dto.AvailabilityResponse;
import com.liftlagbe.ride.dto.CreateRideRequest;
import com.liftlagbe.ride.dto.RideResponse;
import com.liftlagbe.ride.service.RideService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/rides")
public class RideController {
    private final RideService rideService;

    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @PostMapping
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> create(
            @Valid @RequestBody CreateRideRequest request,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(rideService.createRide(userId(authentication), request, authorization));
    }

    @GetMapping("/available")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<List<RideResponse>> available() {
        return ResponseEntity.ok(rideService.availableRides());
    }

    @GetMapping("/current")
    @PreAuthorize("hasRole('DRIVER') or hasRole('PASSENGER')")
    public ResponseEntity<RideResponse> current(
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        boolean driver = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_DRIVER"));
        return rideService.currentRide(userId(authentication), driver, authorization)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/sharing/available")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<List<RideResponse>> availableSharingRides() {
        return ResponseEntity.ok(rideService.availableSharingRides());
    }

    @GetMapping("/{rideId}/sharing-status")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> sharingRideStatus(@PathVariable UUID rideId) {
        return ResponseEntity.ok(Map.of("status", rideService.sharingRideStatus(rideId).name()));
    }

    @GetMapping("/{rideId}/driver-confirmation")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<Void> confirmAssignedDriver(
            @PathVariable UUID rideId,
            Authentication authentication
    ) {
        rideService.verifyAssignedDriver(userId(authentication), rideId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/passenger/history")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<List<RideResponse>> passengerHistory(
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(rideService.passengerHistory(userId(authentication), authorization));
    }

    @GetMapping("/admin/history")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<RideResponse>> adminRideHistory() {
        return ResponseEntity.ok(rideService.adminRideHistory());
    }

    @GetMapping("/driver/history")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<List<RideResponse>> driverHistory(Authentication authentication) {
        return ResponseEntity.ok(rideService.driverHistory(userId(authentication)));
    }

    @GetMapping("/availability")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<AvailabilityResponse> availability(Authentication authentication) {
        return ResponseEntity.ok(rideService.driverAvailability(userId(authentication)));
    }

    @PostMapping("/{rideId}/accept")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> accept(
            @PathVariable UUID rideId,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(rideService.acceptRide(userId(authentication), rideId, authorization));
    }

    @PostMapping("/{rideId}/reject")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> reject(
            @PathVariable UUID rideId,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(rideService.rejectRide(userId(authentication), rideId, authorization));
    }

    @PostMapping("/{rideId}/sharing")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> openSharing(@PathVariable UUID rideId, Authentication authentication) {
        return ResponseEntity.ok(rideService.openSharing(userId(authentication), rideId));
    }

    @PostMapping("/{rideId}/start")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> start(
            @PathVariable UUID rideId,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(rideService.startRide(userId(authentication), rideId, authorization));
    }

    @PostMapping("/{rideId}/complete")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<RideResponse> complete(
            @PathVariable UUID rideId,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(rideService.completeRide(userId(authentication), rideId, authorization));
    }

    @PostMapping("/{rideId}/cancel")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<RideResponse> cancel(@PathVariable UUID rideId, Authentication authentication) {
        return ResponseEntity.ok(rideService.cancelRide(userId(authentication), rideId));
    }

    @PatchMapping("/availability")
    @PreAuthorize("hasRole('DRIVER') or hasRole('ADMIN')")
    public ResponseEntity<AvailabilityResponse> updateAvailability(
            @Valid @RequestBody AvailabilityRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(rideService.updateAvailability(userId(authentication), request));
    }

    private UUID userId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof UUID principal) {
            return principal;
        }
        return UUID.fromString(authentication.getName());
    }
}
