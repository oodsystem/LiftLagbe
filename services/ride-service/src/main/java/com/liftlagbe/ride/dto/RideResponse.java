package com.liftlagbe.ride.dto;

import com.liftlagbe.ride.domain.RideStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record RideResponse(
        UUID id,
        UUID passengerId,
        UUID driverId,
        String pickup,
        String destination,
        Instant departureTime,
        BigDecimal proposedFare,
        RideStatus status
) {
}
