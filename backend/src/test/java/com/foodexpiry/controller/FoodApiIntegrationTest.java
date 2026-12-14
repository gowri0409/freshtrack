package com.foodexpiry.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Full stack (security, JPA on H2, controllers) through MockMvc. */
@SpringBootTest
@AutoConfigureMockMvc
class FoodApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String token;

    @BeforeEach
    void registerUser() throws Exception {
        String body = json.writeValueAsString(Map.of(
                "name", "Test User",
                "email", "user-" + UUID.randomUUID() + "@example.com",
                "password", "password123"));
        String response = mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        token = "Bearer " + json.readTree(response).get("token").asText();
    }

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mvc.perform(get("/api/foods")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"wrongpass1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void seedsDefaultCategories() throws Exception {
        mvc.perform(get("/api/categories").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));
    }

    @Test
    void fullInventoryLifecycleUpdatesDashboard() throws Exception {
        LocalDate today = LocalDate.now();
        long milk = createFood("Milk", today.plusDays(1));
        createFood("Rice", today.plusDays(200));
        createFood("Yogurt", today.minusDays(1));

        mvc.perform(get("/api/dashboard/summary").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.freshCount").value(1))
                .andExpect(jsonPath("$.expiringSoonCount").value(1))
                .andExpect(jsonPath("$.expiredCount").value(1))
                .andExpect(jsonPath("$.expiringSoon[0].name").value("Milk"));

        mvc.perform(get("/api/foods").param("status", "EXPIRED").header("Authorization", token))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Yogurt"));

        mvc.perform(patch("/api/foods/" + milk + "/consume").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disposition").value("CONSUMED"));

        mvc.perform(get("/api/dashboard/summary").header("Authorization", token))
                .andExpect(jsonPath("$.totalItems").value(2));

        mvc.perform(get("/api/reports").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.consumed").value(1))
                .andExpect(jsonPath("$.wastageTrend.length()").value(6));
    }

    @Test
    void usersCannotSeeEachOthersFood() throws Exception {
        long id = createFood("Cheese", LocalDate.now().plusDays(10));
        String otherToken = token;
        registerUser(); // switches `token` to a second user
        mvc.perform(get("/api/foods/" + id).header("Authorization", token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/foods/" + id).header("Authorization", otherToken))
                .andExpect(status().isOk());
    }

    @Test
    void validatesInput() throws Exception {
        mvc.perform(post("/api/foods").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.expiryDate").exists());
    }

    @Test
    void storesIndianNumberTypedWithSpacesInE164() throws Exception {
        mvc.perform(put("/api/users/me").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test User\",\"phone\":\"+91 98765 43210\",\"emailNotifications\":true,"
                                + "\"expiryThresholdDays\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+919876543210"));
    }

    /** Regression: errors used to be forwarded to a blocked /error page and came back as 401 (= forced logout). */
    @Test
    void serverErrorsKeepTheirStatusInsteadOf401() throws Exception {
        mvc.perform(get("/api/foods").param("disposition", "XYZ").header("Authorization", token))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/does-not-exist").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    private long createFood(String name, LocalDate expiry) throws Exception {
        String response = mvc.perform(post("/api/foods").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", name, "expiryDate", expiry.toString()))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(response);
        return node.get("id").asLong();
    }
}
