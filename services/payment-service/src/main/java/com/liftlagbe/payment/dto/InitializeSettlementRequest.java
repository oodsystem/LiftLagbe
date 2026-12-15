package com.liftlagbe.payment.dto;

import com.liftlagbe.payment.domain.PassengerWeight;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record InitializeSettlementRequest(
        @NotNull UUID rideId,
        @NotNull UUID driverId,
        @NotNull @Positive BigDecimal originalFare,
        @NotEmpty @Valid List<PassengerWeight> passengerWeights
) {
}
