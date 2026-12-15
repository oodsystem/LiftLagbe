package com.liftlagbe.sharing.controller;

import com.liftlagbe.sharing.dto.ManifestResponse;
import com.liftlagbe.sharing.dto.ActiveSharingRequestResponse;
import com.liftlagbe.sharing.dto.AcceptedSharingRideResponse;
import com.liftlagbe.sharing.dto.SharingPassengerWeightResponse;
import com.liftlagbe.sharing.dto.PrimarySeatRequest;
import com.liftlagbe.sharing.dto.SharingConfigurationRequest;
import com.liftlagbe.sharing.dto.SharingDecisionRequest;
import com.liftlagbe.sharing.dto.SharingRequestRecord;
import com.liftlagbe.sharing.dto.SharingRequestResponse;
import com.liftlagbe.sharing.service.SharingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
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
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/sharing")
public class SharingController {
    private final SharingService sharingService;

    public SharingController(SharingService sharingService) {
        this.sharingService = sharingService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @GetMapping("/rides/{rideId}")
    public ResponseEntity<ManifestResponse> manifest(@PathVariable UUID rideId) {
        return ResponseEntity.ok(sharingService.getManifest(rideId));
    }

    @PatchMapping("/rides/{rideId}/primary-seat")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<ManifestResponse> selectPrimarySeat(
            @PathVariable UUID rideId,
            @Valid @RequestBody PrimarySeatRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(sharingService.selectPrimarySeat(
                rideId, userId(authentication), request.seat()));
    }

    @PatchMapping("/rides/{rideId}/configuration")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<ManifestResponse> configure(
            @PathVariable UUID rideId,
            @Valid @RequestBody SharingConfigurationRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(sharingService.configureSharing(
                rideId, userId(authentication), request));
    }

    @PostMapping("/rides/{rideId}/requests")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<SharingRequestResponse> requestSeat(
            @PathVariable UUID rideId,
            @Valid @RequestBody SharingRequestRecord request,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(sharingService.createSharingRequest(
                rideId, userId(authentication), request, authorization));
    }

    @GetMapping("/rides/{rideId}/my-request")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<SharingRequestResponse> passengerRequest(
            @PathVariable UUID rideId,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        Optional<SharingRequestResponse> request = sharingService.getPassengerRequest(
                rideId, userId(authentication), authorization);
        return request.isPresent()
                ? ResponseEntity.ok(request.get())
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/requests/mine/active")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<SharingRequestResponse> activePassengerRequest(
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        Optional<SharingRequestResponse> request = sharingService.getActivePassengerRequest(
                userId(authentication), authorization);
        return request.isPresent()
                ? ResponseEntity.ok(request.get())
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/requests/mine/accepted")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<ActiveSharingRequestResponse> acceptedPassengerRequest(Authentication authentication) {
        Optional<ActiveSharingRequestResponse> request =
                sharingService.getAcceptedPassengerRequest(userId(authentication));
        return request.isPresent()
                ? ResponseEntity.ok(request.get())
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/requests/mine/history")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<List<AcceptedSharingRideResponse>> passengerRideHistory(Authentication authentication) {
        return ResponseEntity.ok(sharingService.getPassengerRideHistory(userId(authentication)));
    }

    @GetMapping("/rides/{rideId}/accepted-passengers")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<List<SharingPassengerWeightResponse>> acceptedPassengers(
            @PathVariable UUID rideId,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(sharingService.getAcceptedRidePassengers(rideId, authorization));
    }

    @GetMapping("/rides/{rideId}/requests")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<List<SharingRequestResponse>> requests(
            @PathVariable UUID rideId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(sharingService.getRequests(rideId, userId(authentication)));
    }

    @PatchMapping("/rides/{rideId}/requests/{requestId}")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<ManifestResponse> decide(
            @PathVariable UUID rideId,
            @PathVariable UUID requestId,
            @Valid @RequestBody SharingDecisionRequest decision,
            Authentication authentication,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        return ResponseEntity.ok(sharingService.decideSharingRequest(
                rideId, userId(authentication), requestId, decision, authorization));
    }

    @PostMapping("/rides/{rideId}/cancel")
    @PreAuthorize("hasRole('PASSENGER') or hasRole('ADMIN')")
    public ResponseEntity<ManifestResponse> cancel(
            @PathVariable UUID rideId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(sharingService.cancelSharingRequest(
                rideId, userId(authentication)));
    }

    private UUID userId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof UUID principal) {
            return principal;
        }
        return UUID.fromString(authentication.getName());
    }
}
