package com.liftlagbe.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.liftlagbe.auth.repository.RefreshTokenRepository;
import com.liftlagbe.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @BeforeEach
    void clearUsersExceptAdmin() {
        refreshTokenRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> user.getRoles().stream().noneMatch(role -> role.name().equals("ADMIN")))
                .forEach(user -> userRepository.deleteById(user.getId()));
    }

    @Test
    void registrationRequiresAdminApprovalBeforeLogin() throws Exception {
        String registrationBody = """
                {
                  "fullName": "Test Passenger",
                  "nid": "1234567890",
                  "email": "passenger@example.com",
                  "gender": "FEMALE",
                  "password": "StrongPassword123!",
                  "requestedRoles": ["PASSENGER"]
                }
                """;

        MvcResult registration = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approvalStatus").value("PENDING"))
                .andExpect(jsonPath("$.maskedNid").value("******7890"))
                .andReturn();

        JsonNode registered = objectMapper.readTree(registration.getResponse().getContentAsString());
        String userId = registered.get("id").textValue();
        assertThat(userId).isNotBlank();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"passenger@example.com","password":"StrongPassword123!"}
                                """))
                .andExpect(status().isForbidden());

        String adminLogin = """
                {"email":"test-admin@liftlagbe.local","password":"TestAdminPassword123!"}
                """;
        MvcResult adminResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLogin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminJson = objectMapper.readTree(adminResult.getResponse().getContentAsString());
        String adminToken = adminJson.get("accessToken").textValue();

        mockMvc.perform(patch("/api/auth/admin/users/" + userId + "/approval")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        mockMvc.perform(get("/api/auth/admin/approved")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'passenger@example.com')]").isNotEmpty());

        MvcResult passengerLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"passenger@example.com","password":"StrongPassword123!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andReturn();

        JsonNode passengerTokens = objectMapper.readTree(passengerLogin.getResponse().getContentAsString());
        String oldRefreshToken = passengerTokens.get("refreshToken").textValue();
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", oldRefreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andReturn();

        JsonNode refreshedTokens = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String refreshedAccessToken = refreshedTokens.get("accessToken").textValue();
        String newRefreshToken = refreshedTokens.get("refreshToken").textValue();
        assertThat(newRefreshToken).isNotEqualTo(oldRefreshToken);

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + refreshedAccessToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + newRefreshToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", oldRefreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch("/api/auth/admin/users/" + userId + "/block")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(true));

        mockMvc.perform(get("/api/auth/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == 'passenger@example.com' && @.blocked == true)]").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"passenger@example.com","password":"StrongPassword123!"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", newRefreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + refreshedAccessToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/auth/admin/users/" + userId + "/unblock")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocked").value(false));

        MvcResult unblockedLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"passenger@example.com","password":"StrongPassword123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String activeRefreshToken = objectMapper.readTree(
                unblockedLogin.getResponse().getContentAsString()
        ).get("refreshToken").textValue();

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", activeRefreshToken))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("refreshToken", activeRefreshToken))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectDuplicateEmailAndInvalidDriverRegistration() throws Exception {
        String passenger = """
                {
                  "fullName": "One Passenger",
                  "nid": "1111111111",
                  "email": "unique@example.com",
                  "gender": "MALE",
                  "password": "StrongPassword123!",
                  "requestedRoles": ["PASSENGER"]
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passenger))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(passenger))
                .andExpect(status().isConflict());

        String incompleteDriver = """
                {
                  "fullName": "Incomplete Driver",
                  "nid": "2222222222",
                  "email": "driver@example.com",
                  "gender": "OTHER",
                  "password": "StrongPassword123!",
                  "requestedRoles": ["DRIVER"]
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(incompleteDriver))
                .andExpect(status().isBadRequest());
    }
}
