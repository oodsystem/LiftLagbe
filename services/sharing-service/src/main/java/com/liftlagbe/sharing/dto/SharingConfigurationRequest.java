package com.liftlagbe.sharing.dto;

import com.liftlagbe.sharing.domain.PassengerSeat;
import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record SharingConfigurationRequest(
        @NotNull Boolean enabled,
        @NotNull Set<PassengerSeat> offeredSeats
) {
}
