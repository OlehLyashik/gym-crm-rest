package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.ActivateUserRequest;
import com.epam.gym.dto.request.TraineeRegistrationRequest;
import com.epam.gym.dto.request.UpdateTraineeProfileRequest;
import com.epam.gym.dto.request.UpdateTraineeTrainersRequest;
import com.epam.gym.dto.response.*;
import com.epam.gym.exception.AccessDeniedException;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.GlobalExceptionHandler;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private TraineeService traineeService;

    @Mock
    private TrainerService trainerService;

    @Mock
    private TrainingService trainingService;

    @InjectMocks
    private TraineeController traineeController;

    private String authHeader() {
        return "Basic " + Base64.getEncoder().encodeToString("Oleh.Liashyk:pass".getBytes(StandardCharsets.UTF_8));
    }

    @BeforeEach
    void setUp() {
        WebMvcConfig config = new WebMvcConfig();
        objectMapper = config.objectMapper();
        mockMvc = MockMvcBuilders.standaloneSetup(traineeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .setValidator(config.validator())
                .build();
    }

    @Test
    void registerTrainee_shouldReturn200WithCredentials() throws Exception {
        TraineeRegistrationRequest req = new TraineeRegistrationRequest("Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash");
        when(traineeService.createProfile(any())).thenReturn(new CredentialsResponse("Oleh.Liashyk", "Pass123456"));

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Oleh.Liashyk"))
                .andExpect(jsonPath("$.password").value("Pass123456"));
    }

    @Test
    void registerTrainee_shouldReturn400WhenRequiredMissing() throws Exception {
        TraineeRegistrationRequest req = new TraineeRegistrationRequest(" ", "Liashyk", null, null);

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTraineeProfile_shouldReturn200And403OnAccessDenied() throws Exception {
        TraineeProfileResponse profile = new TraineeProfileResponse(
                "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash", true,
                List.of(new TrainerSummaryResponse("John.Doe", "John", "Doe", 1L, "Fitness"))
        );
        when(traineeService.getByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk")).thenReturn(profile);

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Oleh"))
                .andExpect(jsonPath("$.trainers[0].username").value("John.Doe"));

        doThrow(new AccessDeniedException("Access denied"))
                .when(traineeService).getByUsername("Oleh.Liashyk", "pass", "Other.User");

        mockMvc.perform(get("/api/v1/trainees/Other.User")
                        .header("Authorization", authHeader()))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateTraineeProfile_shouldReturn200AndRejectMismatch() throws Exception {
        UpdateTraineeProfileRequest validReq = new UpdateTraineeProfileRequest(
                "Oleh.Liashyk", "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Kyiv", true
        );
        UpdateTraineeProfileResponse resp = new UpdateTraineeProfileResponse(
                "Oleh.Liashyk", "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Kyiv", true, List.of()
        );
        when(traineeService.updateProfile("Oleh.Liashyk", "pass", validReq)).thenReturn(resp);

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("Kyiv"));

        UpdateTraineeProfileRequest mismatchReq = new UpdateTraineeProfileRequest(
                "Other.User", "Oleh", "Liashyk", null, "Kyiv", true
        );
        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTraineeProfile_shouldReturn200() throws Exception {
        mockMvc.perform(delete("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk());

        verify(traineeService).deleteByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk");
    }

    @Test
    void getNotAssignedTrainers_shouldReturn200() throws Exception {
        when(trainerService.getNotAssignedToTrainee("Oleh.Liashyk", "pass", "Oleh.Liashyk"))
                .thenReturn(List.of(new TrainerSummaryResponse("John.Doe", "John", "Doe", 1L, "Fitness")));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk/unassigned-trainers")
                        .header("Authorization", authHeader()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("John.Doe"));
    }

    @Test
    void updateTraineeTrainers_shouldAllowEmptyListAndReturn404WhenNotFound() throws Exception {
        UpdateTraineeTrainersRequest emptyReq = new UpdateTraineeTrainersRequest("Oleh.Liashyk", List.of());
        when(traineeService.updateTrainersList("Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of()))
                .thenReturn(List.of());

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk/trainers")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emptyReq)))
                .andExpect(status().isOk());

        UpdateTraineeTrainersRequest req = new UpdateTraineeTrainersRequest("Oleh.Liashyk", List.of("John.Doe"));
        when(traineeService.updateTrainersList("Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of("John.Doe")))
                .thenThrow(new EntityNotFoundException("Trainers not found"));

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk/trainers")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTraineeTrainings_shouldReturn200() throws Exception {
        when(trainingService.getTraineeTrainings(
                eq("Oleh.Liashyk"), eq("pass"), eq("Oleh.Liashyk"),
                eq(LocalDate.of(2026, 12, 1)), eq(LocalDate.of(2026, 12, 31)),
                eq("John"), eq("Fitness")
        )).thenReturn(List.of(new TraineeTrainingResponse(
                "Morning Gym", LocalDate.of(2026, 12, 4), "Fitness", 60, "John Doe"
        )));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk/trainings")
                        .header("Authorization", authHeader())
                        .param("periodFrom", "2026-12-01")
                        .param("periodTo", "2026-12-31")
                        .param("trainerName", "John")
                        .param("trainingType", "Fitness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].trainingName").value("Morning Gym"));
    }

    @Test
    void activateOrDeactivateTrainee_shouldReturn200() throws Exception {
        ActivateUserRequest req = new ActivateUserRequest("Oleh.Liashyk", false);

        mockMvc.perform(patch("/api/v1/trainees/Oleh.Liashyk/status")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(traineeService).activateOrDeactivate("Oleh.Liashyk", "pass", "Oleh.Liashyk", false);
    }

    @Test
    void getAndDeleteTrainee_shouldReturn404WhenNotFound() throws Exception {
        when(traineeService.getByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk"))
                .thenThrow(new EntityNotFoundException("Trainee not found"));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader()))
                .andExpect(status().isNotFound());

        doThrow(new EntityNotFoundException("Trainee not found"))
                .when(traineeService).deleteByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk");

        mockMvc.perform(delete("/api/v1/trainees/Oleh.Liashyk")
                        .header("Authorization", authHeader()))
                .andExpect(status().isNotFound());
    }

    @Test
    void activateOrDeactivateTrainee_shouldReturn400WhenRequestInvalid() throws Exception {
        ActivateUserRequest invalidReq = new ActivateUserRequest("", null);

        mockMvc.perform(patch("/api/v1/trainees/Oleh.Liashyk/status")
                        .header("Authorization", authHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());
    }
}