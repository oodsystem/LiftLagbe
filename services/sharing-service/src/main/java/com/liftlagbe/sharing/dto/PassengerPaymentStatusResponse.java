package com.liftlagbe.sharing.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PassengerPaymentStatusResponse(
        UUID rideId,
        BigDecimal amountDue,
        String status,
        String paymentMethod
) {
}
