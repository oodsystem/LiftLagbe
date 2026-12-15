package com.liftlagbe.sharing.dto;

import com.liftlagbe.sharing.domain.PassengerSeat;
import jakarta.validation.constraints.NotNull;

public record PrimarySeatRequest(@NotNull PassengerSeat seat) {
}
