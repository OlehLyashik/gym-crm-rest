package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.ChangePasswordRequest;
import com.epam.gym.exception.AuthenticationException;
import com.epam.gym.exception.GlobalExceptionHandler;
import com.epam.gym.facade.GymFacade;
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

import static org.mockito.ArgumentMatchers.any;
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
    private GymFacade gymFacade;

    @InjectMocks
    private AuthController authController;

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
                        .param("username", "Oleh.Liashyk")
                        .param("password", "secret1234"))
                .andExpect(status().isOk());

        verify(gymFacade).login("Oleh.Liashyk", "secret1234");
    }

    @Test
    void login_shouldReturn401WhenAuthenticationFails() throws Exception {
        doThrow(new AuthenticationException("Invalid username or password"))
                .when(gymFacade).login("Oleh.Liashyk", "wrong");

        mockMvc.perform(get("/api/v1/auth/login")
                        .param("username", "Oleh.Liashyk")
                        .param("password", "wrong"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void changeLogin_shouldReturn200WhenValid() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("Oleh.Liashyk", "oldPass123", "newPass123");

        mockMvc.perform(put("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(gymFacade).changePassword(req);
    }

    @Test
    void changeLogin_shouldReturn400WhenFieldsBlank() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("", "oldPass", "");

        mockMvc.perform(put("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gymFacade);
    }

    @Test
    void login_shouldReturn400WhenParamsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/auth/login"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changeLogin_shouldReturn401WhenOldPasswordInvalid() throws Exception {
        ChangePasswordRequest req = new ChangePasswordRequest("Oleh.Liashyk", "wrongOld", "newPass123");
        doThrow(new AuthenticationException("Invalid username or old password"))
                .when(gymFacade).changePassword(req);

        mockMvc.perform(put("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }
}
