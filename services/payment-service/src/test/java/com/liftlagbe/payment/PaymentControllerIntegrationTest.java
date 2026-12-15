package com.liftlagbe.payment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/payments/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void settlementEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/payments/settlements/00000000-0000-0000-0000-000000000001"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payments/driver/settlements"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payments/admin/settlements"))
                .andExpect(status().isUnauthorized());
    }
}
