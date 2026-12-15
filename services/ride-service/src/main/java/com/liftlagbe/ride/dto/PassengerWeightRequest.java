package com.liftlagbe.ride.dto;

import java.util.UUID;

public record PassengerWeightRequest(UUID passengerId, int weight) {
}
