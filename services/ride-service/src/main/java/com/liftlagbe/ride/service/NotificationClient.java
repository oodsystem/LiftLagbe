package com.liftlagbe.ride.service;

import com.liftlagbe.ride.dto.CreateNotificationRequest;
import com.liftlagbe.ride.exception.RideException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class NotificationClient {
    private final RestClient notificationService;

    public NotificationClient(
            RestClient.Builder restClientBuilder,
            @Value("${notification-service.url:http://localhost:8085}") String notificationServiceUrl
    ) {
        notificationService = restClientBuilder.baseUrl(notificationServiceUrl).build();
    }

    public void create(CreateNotificationRequest request, String authorization) {
        try {
            notificationService.post()
                    .uri("/api/notifications")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new RideException(HttpStatus.SERVICE_UNAVAILABLE, "Could not send ride notification");
        }
    }
}
