package com.liftlagbe.payment.domain;

import java.util.UUID;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PassengerWeight(
        @NotNull UUID passengerId,
        @Positive int weight
) {
}
