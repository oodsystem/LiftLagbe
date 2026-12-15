package com.liftlagbe.auth.dto;

import com.liftlagbe.auth.domain.Gender;
import com.liftlagbe.auth.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RegistrationRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotBlank @Size(max = 50) String nid,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull Gender gender,
        @NotBlank @Size(min = 12, max = 100) String password,
        @NotEmpty Set<UserRole> requestedRoles,
        String vehicleModel,
        String vehicleRegistrationNumber,
        String vehicleDetails
) {
}
