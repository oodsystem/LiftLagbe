package com.liftlagbe.payment.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PaymentRetryRequest(
        @NotNull UUID passengerId,
        @NotNull Boolean succeed
) {
}
