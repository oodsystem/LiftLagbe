package com.liftlagbe.sharing.service;

import com.liftlagbe.sharing.dto.RideStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.UUID;

@Component
public class RideStatusClient {
    private final RestClient rideService;

    public RideStatusClient(
            RestClient.Builder restClientBuilder,
            @Value("${ride-service.url:http://localhost:8082}") String rideServiceUrl
    ) {
        rideService = restClientBuilder.baseUrl(rideServiceUrl).build();
    }

    public RideLifecycleStatus getStatus(UUID rideId, String authorization) {
        RideStatusResponse response = rideService.get()
                .uri("/api/rides/{rideId}/sharing-status", rideId)
                .header(HttpHeaders.AUTHORIZATION, authorization)
                .retrieve()
                .body(RideStatusResponse.class);
        if (response == null || response.status() == null) {
            throw new IllegalStateException("Ride service returned no ride status");
        }
        try {
            return RideLifecycleStatus.valueOf(response.status());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Ride service returned an unknown ride status", exception);
        }
    }

    public void verifyAssignedDriver(UUID rideId, String authorization) {
        try {
            rideService.get()
                    .uri("/api/rides/{rideId}/driver-confirmation", rideId)
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            throw new IllegalStateException("Could not verify the driver for the ride", exception);
        }
    }
}
