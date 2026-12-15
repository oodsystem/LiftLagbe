package com.liftlagbe.ride.service;

import com.liftlagbe.ride.dto.InitializeRideSettlementRequest;
import com.liftlagbe.ride.dto.PassengerPaymentStatusResponse;
import com.liftlagbe.ride.exception.RideException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import org.springframework.core.ParameterizedTypeReference;
import java.util.List;

@Component
public class PaymentSettlementClient {
    private final RestClient paymentService;

    public PaymentSettlementClient(
            RestClient.Builder restClientBuilder,
            @Value("${payment-service.url:http://localhost:8084}") String paymentServiceUrl
    ) {
        paymentService = restClientBuilder.baseUrl(paymentServiceUrl).build();
    }

    public void initializeSettlement(InitializeRideSettlementRequest request, String authorization) {
        try {
            paymentService.post()
                    .uri("/api/payments/settlements")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new RideException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not create the ride payment settlement"
            );
        }
    }

    public boolean hasOutstandingPassengerPayments(String authorization) {
        try {
            List<PassengerPaymentStatusResponse> payments = paymentService.get()
                    .uri("/api/payments/passengers/me")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (payments == null) {
                throw new RideException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Payment service returned no passenger payment history"
                );
            }
            return payments.stream().anyMatch(payment ->
                    !"PAID".equals(payment.status()));
        } catch (RestClientException exception) {
            throw new RideException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not verify outstanding passenger payments"
            );
        }
    }
}
