package com.liftlagbe.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApiGatewayTest {
    @LocalServerPort
    private int port;

    @Autowired
    private org.springframework.cloud.gateway.route.RouteDefinitionLocator routeDefinitionLocator;

    @Test
    void loadsAuthRouteDefinition() {
        var routes = routeDefinitionLocator.getRouteDefinitions().collectList().block();
        org.assertj.core.api.Assertions.assertThat(routes)
                .isNotNull()
                .anyMatch(route -> route.getId().equals("auth-test"));
    }

    @Test
    void actuatorHealthIsAvailable() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
        client.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk();
    }
}
