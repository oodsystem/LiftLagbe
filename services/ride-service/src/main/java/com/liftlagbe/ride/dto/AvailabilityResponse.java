package com.liftlagbe.ride.dto;

import com.liftlagbe.ride.domain.DriverAvailabilityStatus;

import java.util.UUID;

public record AvailabilityResponse(UUID driverId, DriverAvailabilityStatus status) {
}
