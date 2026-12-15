package com.liftlagbe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VehicleUpdateRequest(
        @NotBlank @Size(max = 100) String vehicleModel,
        @NotBlank @Size(max = 50) String vehicleRegistrationNumber,
        @Size(max = 500) String vehicleDetails
) {
}
