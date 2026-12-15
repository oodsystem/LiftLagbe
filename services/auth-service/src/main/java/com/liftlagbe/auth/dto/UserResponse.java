package com.liftlagbe.auth.dto;

import com.liftlagbe.auth.domain.ApprovalStatus;
import com.liftlagbe.auth.domain.Gender;
import com.liftlagbe.auth.domain.UserRole;

import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String maskedNid,
        String email,
        Gender gender,
        ApprovalStatus approvalStatus,
        boolean blocked,
        Set<UserRole> roles,
        String vehicleModel,
        String vehicleRegistrationNumber,
        String vehicleDetails
) {
}
