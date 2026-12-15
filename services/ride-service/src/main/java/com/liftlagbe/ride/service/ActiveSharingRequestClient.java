package com.liftlagbe.ride.service;

import com.liftlagbe.ride.dto.ActiveSharingRequestResponse;
import com.liftlagbe.ride.exception.RideException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Component
public class ActiveSharingRequestClient {
    private final RestClient sharingService;

    public ActiveSharingRequestClient(
            RestClient.Builder restClientBuilder,
            @Value("${sharing-service.url:http://localhost:8083}") String sharingServiceUrl
    ) {
        sharingService = restClientBuilder.baseUrl(sharingServiceUrl).build();
    }

    public Optional<ActiveSharingRequestResponse> getAcceptedRequest(String authorization) {
        try {
            Optional<ActiveSharingRequestResponse> request = Optional.ofNullable(sharingService.get()
                    .uri("/api/sharing/requests/mine/accepted")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(ActiveSharingRequestResponse.class));
            return request.filter(response -> "ACCEPTED".equals(response.status()));
        } catch (HttpClientErrorException.NotFound ignored) {
            return Optional.empty();
        } catch (RestClientException exception) {
            throw new RideException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not verify an active seat-sharing ride"
            );
        }
    }
}
