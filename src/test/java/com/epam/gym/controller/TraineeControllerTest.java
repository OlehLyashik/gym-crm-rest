package com.epam.gym.controller;

import com.epam.gym.config.WebMvcConfig;
import com.epam.gym.dto.request.ActivateUserRequest;
import com.epam.gym.dto.request.TraineeRegistrationRequest;
import com.epam.gym.dto.request.UpdateTraineeProfileRequest;
import com.epam.gym.dto.request.UpdateTraineeTrainersRequest;
import com.epam.gym.dto.response.*;
import com.epam.gym.exception.EntityNotFoundException;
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
class TraineeControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @Mock
    private GymFacade gymFacade;

    @InjectMocks
    private TraineeController traineeController;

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
    void registerTrainee_shouldReturn201WithCredentials() throws Exception {
        TraineeRegistrationRequest req = new TraineeRegistrationRequest("Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash");
        when(gymFacade.registerTrainee(any())).thenReturn(new CredentialsResponse("Oleh.Liashyk", "Pass123456"));

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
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
    void getTraineeProfile_shouldReturn200() throws Exception {
        TraineeProfileResponse profile = new TraineeProfileResponse(
                "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash", true,
                List.of(new TrainerSummaryResponse("John.Doe", "John", "Doe", 1L, "Fitness"))
        );
        when(gymFacade.getTraineeProfile("Oleh.Liashyk", "pass", "Oleh.Liashyk")).thenReturn(profile);

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Oleh"))
                .andExpect(jsonPath("$.trainers[0].username").value("John.Doe"));
    }

    @Test
    void updateTraineeProfile_shouldReturn200AndRejectMismatch() throws Exception {
        UpdateTraineeProfileRequest validReq = new UpdateTraineeProfileRequest(
                "Oleh.Liashyk", "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Kyiv", true
        );
        UpdateTraineeProfileResponse resp = new UpdateTraineeProfileResponse(
                "Oleh.Liashyk", "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Kyiv", true, List.of()
        );
        when(gymFacade.updateTraineeProfile("Oleh.Liashyk", "pass", validReq)).thenReturn(resp);

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("Kyiv"));

        UpdateTraineeProfileRequest mismatchReq = new UpdateTraineeProfileRequest(
                "Other.User", "Oleh", "Liashyk", null, "Kyiv", true
        );
        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTraineeProfile_shouldReturn200() throws Exception {
        mockMvc.perform(delete("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isOk());

        verify(gymFacade).deleteTraineeProfile("Oleh.Liashyk", "pass", "Oleh.Liashyk");
    }

    @Test
    void getNotAssignedTrainers_shouldReturn200() throws Exception {
        when(gymFacade.getNotAssignedTrainers("Oleh.Liashyk", "pass", "Oleh.Liashyk"))
                .thenReturn(List.of(new TrainerSummaryResponse("John.Doe", "John", "Doe", 1L, "Fitness")));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk/unassigned-trainers")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("John.Doe"));
    }

    @Test
    void updateTraineeTrainers_shouldReturn200And404WhenNotFound() throws Exception {
        UpdateTraineeTrainersRequest req = new UpdateTraineeTrainersRequest("Oleh.Liashyk", List.of("John.Doe"));
        when(gymFacade.updateTraineeTrainers("Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of("John.Doe")))
                .thenReturn(List.of(new TrainerSummaryResponse("John.Doe", "John", "Doe", 1L, "Fitness")));

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk/trainers")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("John.Doe"));

        when(gymFacade.updateTraineeTrainers("Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of("John.Doe")))
                .thenThrow(new EntityNotFoundException("Trainers not found"));

        mockMvc.perform(put("/api/v1/trainees/Oleh.Liashyk/trainers")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTraineeTrainings_shouldReturn200() throws Exception {
        when(gymFacade.getTraineeTrainings(
                eq("Oleh.Liashyk"), eq("pass"), eq("Oleh.Liashyk"),
                eq(LocalDate.of(2026, 12, 1)), eq(LocalDate.of(2026, 12, 31)),
                eq("John"), eq("Fitness")
        )).thenReturn(List.of(new TraineeTrainingResponse(
                "Morning Gym", LocalDate.of(2026, 12, 4), "Fitness", 60, "John Doe"
        )));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk/trainings")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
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
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());

        verify(gymFacade).setTraineeActiveStatus("Oleh.Liashyk", "pass", "Oleh.Liashyk", false);
    }

    @Test
    void getAndDeleteTrainee_shouldReturn404WhenNotFound() throws Exception {
        when(gymFacade.getTraineeProfile("Oleh.Liashyk", "pass", "Oleh.Liashyk"))
                .thenThrow(new EntityNotFoundException("Trainee not found"));

        mockMvc.perform(get("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isNotFound());

        doThrow(new EntityNotFoundException("Trainee not found"))
                .when(gymFacade).deleteTraineeProfile("Oleh.Liashyk", "pass", "Oleh.Liashyk");

        mockMvc.perform(delete("/api/v1/trainees/Oleh.Liashyk")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass"))
                .andExpect(status().isNotFound());
    }

    @Test
    void activateOrDeactivateTrainee_shouldReturn400WhenRequestInvalid() throws Exception {
        ActivateUserRequest invalidReq = new ActivateUserRequest("", null);

        mockMvc.perform(patch("/api/v1/trainees/Oleh.Liashyk/status")
                        .header("X-Auth-Username", "Oleh.Liashyk")
                        .header("X-Auth-Password", "pass")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidReq)))
                .andExpect(status().isBadRequest());
    }
}
