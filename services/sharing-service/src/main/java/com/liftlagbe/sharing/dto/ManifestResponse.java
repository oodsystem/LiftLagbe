package com.liftlagbe.sharing.dto;

import com.liftlagbe.sharing.domain.PassengerSeat;
import com.liftlagbe.sharing.domain.SharingStatus;

import java.util.List;
import java.util.UUID;

public record ManifestResponse(
        UUID rideId,
        UUID primaryPassengerId,
        PassengerSeat primarySeat,
        boolean sharingEnabled,
        List<PassengerSeat> offeredSeats,
        List<SeatOccupantResponse> occupants
) {
    public record SeatOccupantResponse(
            UUID passengerId,
            PassengerSeat seat,
            SharingStatus status
    ) {
    }
}
