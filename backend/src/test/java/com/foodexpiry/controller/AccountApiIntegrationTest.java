package com.foodexpiry.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodexpiry.exception.BadRequestException;
import com.foodexpiry.security.GoogleTokenVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Google sign-in, password change and account deletion through the real API (Google itself is mocked). */
@SpringBootTest
@AutoConfigureMockMvc
class AccountApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockitoBean GoogleTokenVerifier google;

    @Test
    void configExposesAppNameAndGoogleClientId() throws Exception {
        when(google.clientId()).thenReturn("abc.apps.googleusercontent.com");
        mvc.perform(get("/api/auth/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appName").value("FreshTrack"))
                .andExpect(jsonPath("$.googleClientId").value("abc.apps.googleusercontent.com"));
    }

    @Test
    void googleSignInCreatesAccountThenLogsIntoTheSameOne() throws Exception {
        String email = "g-" + UUID.randomUUID() + "@gmail.com";
        when(google.verify("good-token")).thenReturn(new GoogleTokenVerifier.GoogleUser(email, "Gita G", true));

        String first = googleLogin("good-token", 200);
        String second = googleLogin("good-token", 200);

        long id1 = json.readTree(first).at("/user/id").asLong();
        long id2 = json.readTree(second).at("/user/id").asLong();
        org.assertj.core.api.Assertions.assertThat(id1).isEqualTo(id2);
        org.assertj.core.api.Assertions.assertThat(json.readTree(first).at("/user/hasPassword").asBoolean()).isFalse();

        // A new Google account gets the default categories and can set a password without the current one.
        String token = "Bearer " + json.readTree(first).get("token").asText();
        mvc.perform(get("/api/categories").header("Authorization", token)).andExpect(jsonPath("$.length()").value(8));
        mvc.perform(put("/api/users/me/password").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"newPassword\":\"newpassword1\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "newpassword1"))))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsUnverifiedOrInvalidGoogleTokens() throws Exception {
        when(google.verify("unverified")).thenReturn(new GoogleTokenVerifier.GoogleUser("x@gmail.com", "X", false));
        when(google.verify("bad")).thenThrow(new BadRequestException("Google sign-in failed: invalid or expired token"));
        googleLogin("unverified", 400);
        googleLogin("bad", 400);
    }

    @Test
    void changePasswordNeedsTheCurrentOne() throws Exception {
        String email = "p-" + UUID.randomUUID() + "@example.com";
        String token = register(email);
        mvc.perform(put("/api/users/me/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrongpass1\",\"newPassword\":\"newpassword1\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/me/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"password123\",\"newPassword\":\"newpassword1\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "newpassword1"))))
                .andExpect(status().isOk());
    }

    @Test
    void deleteAccountRemovesEverything() throws Exception {
        String email = "d-" + UUID.randomUUID() + "@example.com";
        String token = register(email);
        mvc.perform(post("/api/foods").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "Milk", "expiryDate", LocalDate.now().plusDays(1).toString()))))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/users/me").header("Authorization", token)).andExpect(status().isNoContent());

        mvc.perform(get("/api/users/me").header("Authorization", token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "password", "password123"))))
                .andExpect(status().isUnauthorized());
        register(email); // the email address is free again
    }

    private String googleLogin(String credential, int expectedStatus) throws Exception {
        return mvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("credential", credential))))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    private String register(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "T", "email", email, "password", "password123"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("token").asText();
    }
}
