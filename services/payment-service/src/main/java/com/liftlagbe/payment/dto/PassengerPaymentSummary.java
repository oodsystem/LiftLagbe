package com.liftlagbe.payment.dto;

import com.liftlagbe.payment.domain.PaymentMethod;
import com.liftlagbe.payment.domain.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PassengerPaymentSummary(
        UUID rideId,
        BigDecimal amountDue,
        PaymentStatus status,
        PaymentMethod paymentMethod
) {
}
