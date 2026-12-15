package com.liftlagbe.sharing.dto;

import java.util.UUID;

public record ActiveSharingRequestResponse(UUID rideId, String status) {
}
