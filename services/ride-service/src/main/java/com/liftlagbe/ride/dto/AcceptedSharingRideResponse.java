package com.liftlagbe.ride.dto;

import java.util.UUID;

public record AcceptedSharingRideResponse(UUID rideId, String status) {
}
