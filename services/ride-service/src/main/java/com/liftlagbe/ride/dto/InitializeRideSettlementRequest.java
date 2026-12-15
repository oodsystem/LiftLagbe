package com.liftlagbe.ride.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record InitializeRideSettlementRequest(
        UUID rideId,
        UUID driverId,
        BigDecimal originalFare,
        List<PassengerWeightRequest> passengerWeights
) {
}
