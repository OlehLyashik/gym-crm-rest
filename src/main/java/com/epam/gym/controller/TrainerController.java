package com.epam.gym.controller;

import com.epam.gym.dto.request.ActivateUserRequest;
import com.epam.gym.dto.request.TrainerRegistrationRequest;
import com.epam.gym.dto.request.UpdateTrainerProfileRequest;
import com.epam.gym.dto.response.*;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trainers")
@Tag(name = "Trainers", description = "Trainer registration, profile, and trainings management")
public class TrainerController {

    private final TrainerService trainerService;
    private final TrainingService trainingService;

    public TrainerController(TrainerService trainerService, TrainingService trainingService) {
        this.trainerService = trainerService;
        this.trainingService = trainingService;
    }

    @PostMapping
    @Operation(summary = "Register Trainer", description = "Creates a new trainer profile and generates username and password")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainer registered successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "404", description = "Training type specialization not found")
    })
    public ResponseEntity<CredentialsResponse> registerTrainer(
            @Valid @RequestBody TrainerRegistrationRequest request
    ) {
        CredentialsResponse response = trainerService.createProfile(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get Trainer Profile", description = "Retrieves trainer profile details and assigned trainees")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<TrainerProfileResponse> getTrainerProfile(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("username") String username
    ) {
        var creds = AuthHeaderParser.parse(authorization);
        return ResponseEntity.ok(trainerService.getByUsername(creds.username(), creds.password(), username));    }

    @PutMapping("/{username}")
    @Operation(summary = "Update Trainer Profile", description = "Updates trainer personal details and active status (specialization is read-only)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<UpdateTrainerProfileResponse> updateTrainerProfile(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("username") String username,
            @Valid @RequestBody UpdateTrainerProfileRequest request
    ) {
        if (!username.equals(request.username())) {
            throw new ValidationException("Path username and body username must match");
        }
        var creds = AuthHeaderParser.parse(authorization);
        return ResponseEntity.ok(trainerService.updateProfile(creds.username(), creds.password(), request));    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get Trainer Trainings List", description = "Retrieves trainer trainings filtered by optional criteria")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainerTrainings(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("username") String username,
            @RequestParam(value = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(value = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(value = "traineeName", required = false) String traineeName
    ) {
        var creds = AuthHeaderParser.parse(authorization);
        return ResponseEntity.ok(
                trainingService.getTrainerTrainings(creds.username(), creds.password(), username, periodFrom, periodTo, traineeName)        );
    }

    @PatchMapping("/{username}/status")
    @Operation(summary = "Activate/De-Activate Trainer", description = "Non-idempotent status toggle for trainer profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed"),
            @ApiResponse(responseCode = "400", description = "Already in target state or invalid request"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<Void> activateOrDeactivateTrainer(
            @RequestHeader("Authorization") String authorization,
            @PathVariable("username") String username,
            @Valid @RequestBody ActivateUserRequest request
    ) {
        if (!username.equals(request.username())) {
            throw new ValidationException("Path username and body username must match");
        }
        var creds = AuthHeaderParser.parse(authorization);
        trainerService.activateOrDeactivate(creds.username(), creds.password(), username, request.isActive());
        return ResponseEntity.ok().build();
    }
}
