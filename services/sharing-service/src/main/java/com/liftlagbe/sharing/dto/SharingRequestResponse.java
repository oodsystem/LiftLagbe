package com.liftlagbe.sharing.dto;

import com.liftlagbe.sharing.domain.PassengerSeat;
import com.liftlagbe.sharing.domain.SharingStatus;

import java.util.UUID;

public record SharingRequestResponse(
        UUID id,
        UUID rideId,
        UUID passengerId,
        PassengerSeat seat,
        SharingStatus status
) {
}
