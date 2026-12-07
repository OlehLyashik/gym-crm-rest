package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.ActivateUserRequest;
import com.epam.gym.dto.request.TrainerRegistrationRequest;
import com.epam.gym.dto.request.UpdateTrainerProfileRequest;
import com.epam.gym.dto.response.*;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private GymFacade gymFacade;

    @InjectMocks
    private TrainerController trainerController;

    @BeforeEach
    void setUp() {
        WebMvcConfig config = new WebMvcConfig();
        objectMapper = config.objectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(trainerController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .setValidator(config.validator())
                .build();
    }

    @Test
    void registerTrainer_shouldReturn201WithCredentials() throws Exception {
        TrainerRegistrationRequest req = new TrainerRegistrationRequest("John", "Doe", 1L);
        when(gymFacade.registerTrainer(any())).thenReturn(new CredentialsResponse("John.Doe", "Pass123456"));

        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("John.Doe"));
    }

    @Test
    void getTrainerProfile_shouldReturn200() throws Exception {
        TrainerProfileResponse resp = new TrainerProfileResponse(
                "John", "Doe", 1L, "Fitness", true,
                List.of(new TraineeSummaryResponse("Oleh.Liashyk", "Oleh", "Liashyk"))
        );
        when(gymFacade.getTrainerProfile("John.Doe", "pass", "John.Doe")).thenReturn(resp);

        mockMvc.perform(get("/api/v1/trainers/John.Doe")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specializationName").value("Fitness"))
                .andExpect(jsonPath("$.trainees[0].username").value("Oleh.Liashyk"));
    }

    @Test
    void updateTrainerProfile_shouldReturn200AndRejectMismatch() throws Exception {
        UpdateTrainerProfileRequest req = new UpdateTrainerProfileRequest("John.Doe", "John", "Smith", 1L, true);
        UpdateTrainerProfileResponse resp = new UpdateTrainerProfileResponse(
                "John.Doe", "John", "Smith", 1L, "Fitness", true, List.of()
        );
        when(gymFacade.updateTrainerProfile("John.Doe", "pass", req)).thenReturn(resp);

        mockMvc.perform(put("/api/v1/trainers/John.Doe")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Smith"));

        UpdateTrainerProfileRequest mismatch = new UpdateTrainerProfileRequest("Other", "John", "Smith", 1L, true);
        mockMvc.perform(put("/api/v1/trainers/John.Doe")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatch)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrainerTrainings_shouldReturn200() throws Exception {
        when(gymFacade.getTrainerTrainings("John.Doe", "pass", "John.Doe", null, null, "Oleh"))
                .thenReturn(List.of(new TrainerTrainingResponse(
                        "Evening Cardio", LocalDate.of(2026, 12, 4), "Fitness", 45, "Oleh Liashyk"
                )));

        mockMvc.perform(get("/api/v1/trainers/John.Doe/trainings")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass")
                        .param("traineeName", "Oleh"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].traineeName").value("Oleh Liashyk"));
    }

    @Test
    void activateOrDeactivateTrainer_shouldReturn200() throws Exception {
        ActivateUserRequest req = new ActivateUserRequest("John.Doe", false);

        mockMvc.perform(patch("/api/v1/trainers/John.Doe/status")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(gymFacade).setTrainerActiveStatus("John.Doe", "pass", "John.Doe", false);
    }

    @Test
    void registerAndGetTrainer_shouldReturn400And404OnInvalidInputOrMissing() throws Exception {
        TrainerRegistrationRequest invalidReq = new TrainerRegistrationRequest("John", "Doe", null);
        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());

        when(gymFacade.getTrainerProfile("John.Doe", "pass", "John.Doe"))
                .thenThrow(new com.epam.gym.exception.EntityNotFoundException("Trainer not found"));

        mockMvc.perform(get("/api/v1/trainers/John.Doe")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isNotFound());
    }

    @Test
    void activateOrDeactivateTrainer_shouldReturn400WhenInvalid() throws Exception {
        ActivateUserRequest invalidReq = new ActivateUserRequest("", null);

        mockMvc.perform(patch("/api/v1/trainers/John.Doe/status")
                        .header("X-Auth-Username", "John.Doe")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());
    }
}
