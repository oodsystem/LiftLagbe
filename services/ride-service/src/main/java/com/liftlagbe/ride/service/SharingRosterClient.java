package com.liftlagbe.ride.service;

import com.liftlagbe.ride.dto.SharingPassengerWeightResponse;
import com.liftlagbe.ride.exception.RideException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.UUID;

@Component
public class SharingRosterClient {
    private final RestClient sharingService;

    public SharingRosterClient(
            RestClient.Builder restClientBuilder,
            @Value("${sharing-service.url:http://localhost:8083}") String sharingServiceUrl
    ) {
        sharingService = restClientBuilder.baseUrl(sharingServiceUrl).build();
    }

    public List<SharingPassengerWeightResponse> getAcceptedPassengers(UUID rideId, String authorization) {
        try {
            List<SharingPassengerWeightResponse> passengers = sharingService.get()
                    .uri("/api/sharing/rides/{rideId}/accepted-passengers", rideId)
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new org.springframework.core.ParameterizedTypeReference<>() {
                    });
            return passengers == null ? List.of() : passengers;
        } catch (HttpClientErrorException.NotFound ignored) {
            return List.of();
        } catch (RestClientException exception) {
            throw new RideException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not load accepted seat-sharing passengers"
            );
        }
    }
}
