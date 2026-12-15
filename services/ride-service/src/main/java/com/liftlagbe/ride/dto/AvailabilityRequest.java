package com.liftlagbe.ride.dto;

import com.liftlagbe.ride.domain.DriverAvailabilityStatus;
import jakarta.validation.constraints.NotNull;

public record AvailabilityRequest(@NotNull DriverAvailabilityStatus status) {
}
