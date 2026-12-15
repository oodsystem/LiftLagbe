package com.liftlagbe.auth.dto;

import com.liftlagbe.auth.domain.ApprovalStatus;
import jakarta.validation.constraints.NotNull;

public record ApprovalRequest(@NotNull ApprovalStatus status) {
}
