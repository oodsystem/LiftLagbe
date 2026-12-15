package com.liftlagbe.ride.dto;

import java.util.UUID;

public record ActiveSharingRequestResponse(UUID rideId, String status) {
}
