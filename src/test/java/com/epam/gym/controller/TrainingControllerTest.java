package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.AddTrainingRequest;
import com.epam.gym.dto.response.TrainingTypeResponse;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.GlobalExceptionHandler;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TrainingService;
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
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private TrainingService trainingService;

    @InjectMocks
    private TrainingController trainingController;
    @Mock
    private AuthService authService;

    private String authHeader() {
        return "Basic " + Base64.getEncoder().encodeToString("Oleh.Liashyk:pass".getBytes(StandardCharsets.UTF_8));
    }

    @BeforeEach
    void setUp() {
        WebMvcConfig config = new WebMvcConfig();
        objectMapper = config.objectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(trainingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .setValidator(config.validator())
                .build();
    }

    @Test
    void addTraining_shouldReturn200WhenValid() throws Exception {
        AddTrainingRequest req = new AddTrainingRequest(
                "Oleh.Liashyk", "John.Doe", "Strength", LocalDate.of(2026, 12, 4), 60
        );

        mockMvc.perform(post("/api/v1/trainings")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(trainingService).addTraining("Oleh.Liashyk", "pass", req);
    }

    @Test
    void addTraining_shouldReturn400WhenDurationNegative() throws Exception {
        AddTrainingRequest req = new AddTrainingRequest(
                "Oleh.Liashyk", "John.Doe", "Strength", LocalDate.of(2026, 12, 4), -10
        );

        mockMvc.perform(post("/api/v1/trainings")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrainingTypes_shouldReturn200() throws Exception {
        when(trainingService.getAllTrainingTypes())
                .thenReturn(List.of(new TrainingTypeResponse(1L, "Fitness"), new TrainingTypeResponse(2L, "Yoga")));

        mockMvc.perform(get("/api/v1/training-types")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingType").value("Fitness"))
                .andExpect(jsonPath("$[1].id").value(2));
    }

    @Test
    void addTraining_shouldReturn404WhenParticipantNotFound() throws Exception {
        AddTrainingRequest req = new AddTrainingRequest(
                "Oleh.Liashyk", "Missing.Trainer", "Strength", LocalDate.of(2026, 12, 4), 60
        );
        doThrow(new EntityNotFoundException("Trainer not found"))
                .when(trainingService).addTraining("Oleh.Liashyk", "pass", req);

        mockMvc.perform(post("/api/v1/trainings")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }
}