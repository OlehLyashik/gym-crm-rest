package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.ChangePasswordRequest;
import com.epam.gym.exception.AuthenticationException;
import com.epam.gym.exception.GlobalExceptionHandler;
import com.epam.gym.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private String basicAuth(String user, String pass) {
        return "Basic " + Base64.getEncoder().encodeToString((user + ":" + pass).getBytes(StandardCharsets.UTF_8));
    }

    @BeforeEach
    void setUp() {
        WebMvcConfig config = new WebMvcConfig();
        objectMapper = config.objectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .setValidator(config.validator())
                .build();
    }

    @Test
    void login_shouldReturn200WhenValid() throws Exception {
        mockMvc.perform(get("/api/v1/auth/login")
                        .header("Authorization", basicAuth("Oleh.Liashyk", "secret1234")))
                .andExpect(status().isOk());

        verify(authService).login("Oleh.Liashyk", "secret1234");
    }

    @Test
    void login_shouldReturn401WhenAuthenticationFails() throws Exception {
        doThrow(new AuthenticationException("Invalid username or password"))
                .when(authService).login("Oleh.Liashyk", "wrong");

        mockMvc.perform(get("/api/v1/auth/login")
                        .header("Authorization", basicAuth("Oleh.Liashyk", "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void login_shouldReturn400WhenBodyMissing() throws Exception {
        mockMvc.perform(get("/api/v1/auth/login"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void changeLogin_shouldReturn200WhenValid() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("Oleh.Liashyk", "oldPass123", "newPass123");

        mockMvc.perform(put("/api/v1/auth/login")
                        .header("Authorization", basicAuth("Oleh.Liashyk", "oldPass123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(authService).changePassword("Oleh.Liashyk", "oldPass123", "newPass123");
    }

    @Test
    void changeLogin_shouldReturn400WhenFieldsBlank() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("", "oldPass", "");

        mockMvc.perform(put("/api/v1/auth/login")
                        .header("Authorization", basicAuth("Oleh.Liashyk", "oldPass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    @Test
    void changeLogin_shouldReturn401WhenOldPasswordInvalid() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("Oleh.Liashyk", "wrongOld", "newPass123");
        doThrow(new AuthenticationException("Invalid username or old password"))
                .when(authService).changePassword("Oleh.Liashyk", "wrongOld", "newPass123");

        mockMvc.perform(put("/api/v1/auth/login")
                        .header("Authorization", basicAuth("Oleh.Liashyk", "wrongOld"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }
}