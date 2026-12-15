package com.liftlagbe.sharing.dto;

import com.liftlagbe.sharing.domain.SharingStatus;
import jakarta.validation.constraints.NotNull;

public record SharingDecisionRequest(@NotNull SharingStatus status) {
}
