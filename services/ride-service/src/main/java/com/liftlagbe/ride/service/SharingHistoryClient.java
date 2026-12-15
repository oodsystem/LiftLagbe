package com.liftlagbe.ride.service;

import com.liftlagbe.ride.dto.AcceptedSharingRideResponse;
import com.liftlagbe.ride.exception.RideException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class SharingHistoryClient {
    private final RestClient sharingService;

    public SharingHistoryClient(
            RestClient.Builder restClientBuilder,
            @Value("${sharing-service.url:http://localhost:8083}") String sharingServiceUrl
    ) {
        sharingService = restClientBuilder.baseUrl(sharingServiceUrl).build();
    }

    public List<AcceptedSharingRideResponse> getPassengerRideHistory(String authorization) {
        try {
            List<AcceptedSharingRideResponse> rides = sharingService.get()
                    .uri("/api/sharing/requests/mine/history")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return rides == null ? List.of() : rides;
        } catch (RestClientException exception) {
            throw new RideException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not load accepted seat-sharing ride history"
            );
        }
    }
}
