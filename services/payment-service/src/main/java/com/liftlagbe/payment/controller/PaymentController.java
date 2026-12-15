package com.liftlagbe.payment.controller;

import com.liftlagbe.payment.dto.InitializeSettlementRequest;
import com.liftlagbe.payment.dto.PassengerPaymentSummary;
import com.liftlagbe.payment.dto.PaymentRetryRequest;
import com.liftlagbe.payment.dto.SettlementResponse;
import com.liftlagbe.payment.exception.PaymentException;
import com.liftlagbe.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @PostMapping("/settlements")
    @PreAuthorize("hasRole('ADMIN') or hasRole('DRIVER')")
    public ResponseEntity<SettlementResponse> initialize(
            @Valid @RequestBody InitializeSettlementRequest request,
            Authentication authentication
    ) {
        boolean driver = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_DRIVER"));
        if (driver && !request.driverId().equals(userId(authentication))) {
            throw new PaymentException(HttpStatus.FORBIDDEN, "Driver cannot initialize another driver's settlement");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.initializeSettlement(request));
    }

    @PostMapping("/settlements/{rideId}/retry")
    @PreAuthorize("hasRole('ADMIN') or hasRole('PASSENGER') or hasRole('DRIVER')")
    public ResponseEntity<SettlementResponse> retry(
            @PathVariable UUID rideId,
            @Valid @RequestBody PaymentRetryRequest request
    ) {
        return ResponseEntity.ok(paymentService.retryPayment(rideId, request));
    }

    @PostMapping("/settlements/{rideId}/cash")
    @PreAuthorize("hasRole('PASSENGER')")
    public ResponseEntity<SettlementResponse> payCash(
            @PathVariable UUID rideId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(paymentService.recordCashPayment(rideId, userId(authentication)));
    }

    @GetMapping("/passengers/me")
    @PreAuthorize("hasRole('PASSENGER')")
    public ResponseEntity<List<PassengerPaymentSummary>> passengerPayments(Authentication authentication) {
        return ResponseEntity.ok(paymentService.passengerPayments(userId(authentication)));
    }

    @GetMapping("/driver/settlements")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<List<SettlementResponse>> driverSettlements(Authentication authentication) {
        return ResponseEntity.ok(paymentService.driverSettlements(userId(authentication)));
    }

    @GetMapping("/admin/settlements")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<SettlementResponse>> adminSettlements() {
        return ResponseEntity.ok(paymentService.adminSettlements());
    }

    @PostMapping("/settlements/{rideId}/refund/{passengerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SettlementResponse> refund(
            @PathVariable UUID rideId,
            @PathVariable UUID passengerId
    ) {
        return ResponseEntity.ok(paymentService.refundPayment(rideId, passengerId));
    }

    @GetMapping("/settlements/{rideId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('DRIVER') or hasRole('PASSENGER')")
    public ResponseEntity<SettlementResponse> getSettlement(@PathVariable UUID rideId) {
        return ResponseEntity.ok(paymentService.getSettlement(rideId));
    }

    private UUID userId(Authentication authentication) {
        if (authentication.getPrincipal() instanceof UUID principal) {
            return principal;
        }
        return UUID.fromString(authentication.getName());
    }
}
