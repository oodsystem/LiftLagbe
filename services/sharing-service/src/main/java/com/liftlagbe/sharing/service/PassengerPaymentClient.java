package com.liftlagbe.sharing.service;

import com.liftlagbe.sharing.dto.PassengerPaymentStatusResponse;
import com.liftlagbe.sharing.exception.SharingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class PassengerPaymentClient {
    private final RestClient paymentService;

    public PassengerPaymentClient(
            RestClient.Builder restClientBuilder,
            @Value("${payment-service.url:http://localhost:8084}") String paymentServiceUrl
    ) {
        paymentService = restClientBuilder.baseUrl(paymentServiceUrl).build();
    }

    public boolean hasOutstandingPayments(String authorization) {
        try {
            List<PassengerPaymentStatusResponse> payments = paymentService.get()
                    .uri("/api/payments/passengers/me")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (payments == null) {
                throw new SharingException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Payment service returned no passenger payment history"
                );
            }
            return payments.stream().anyMatch(payment ->
                    !"PAID".equals(payment.status()));
        } catch (RestClientException exception) {
            throw new SharingException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not verify outstanding passenger payments"
            );
        }
    }
}
