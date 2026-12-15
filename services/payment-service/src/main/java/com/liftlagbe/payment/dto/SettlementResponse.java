package com.liftlagbe.payment.dto;

import com.liftlagbe.payment.domain.PaymentStatus;
import com.liftlagbe.payment.domain.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SettlementResponse(
        UUID rideId,
        UUID driverId,
        String currency,
        BigDecimal originalFare,
        BigDecimal totalDue,
        BigDecimal totalCollected,
        BigDecimal outstandingBalance,
        BigDecimal platformCommission,
        BigDecimal driverEarnings,
        boolean settled,
        boolean frozen,
        List<PassengerPaymentResponse> payments
) {
    public record PassengerPaymentResponse(
            UUID passengerId,
            BigDecimal amountDue,
            BigDecimal amountPaid,
            PaymentStatus status,
            PaymentMethod paymentMethod
    ) {
    }
}
