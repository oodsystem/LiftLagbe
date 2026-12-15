package com.liftlagbe.ride.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateRideRequest(
        @NotBlank @Size(max = 200) String pickup,
        @NotBlank @Size(max = 200) String destination,
        @NotNull @Future Instant departureTime,
        @NotNull @Positive BigDecimal proposedFare
) {
}
