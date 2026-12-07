package com.epam.gym.controller;

import com.epam.gym.dto.request.ActivateUserRequest;
import com.epam.gym.dto.request.TraineeRegistrationRequest;
import com.epam.gym.dto.request.UpdateTraineeProfileRequest;
import com.epam.gym.dto.request.UpdateTraineeTrainersRequest;
import com.epam.gym.dto.response.*;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.facade.GymFacade;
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
@RequestMapping("/api/v1/trainees")
@Tag(name = "Trainees", description = "Trainee registration, profile, trainers, and trainings management")
public class TraineeController {

    private final GymFacade gymFacade;

    public TraineeController(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @PostMapping
    @Operation(summary = "Register Trainee", description = "Creates a new trainee profile and generates username and password")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trainee registered successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed")
    })
    public ResponseEntity<CredentialsResponse> registerTrainee(
            @Valid @RequestBody TraineeRegistrationRequest request
    ) {
        CredentialsResponse response = gymFacade.registerTrainee(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get Trainee Profile", description = "Retrieves trainee profile details and assigned trainers")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "404", description = "Trainee not found")
    })
    public ResponseEntity<TraineeProfileResponse> getTraineeProfile(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username
    ) {
        return ResponseEntity.ok(gymFacade.getTraineeProfile(authUsername, authPassword, username));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update Trainee Profile", description = "Updates trainee personal details and active status")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<UpdateTraineeProfileResponse> updateTraineeProfile(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username,
            @Valid @RequestBody UpdateTraineeProfileRequest request
    ) {
        if (!username.equals(request.username())) {
            throw new ValidationException("Path username and body username must match");
        }
        return ResponseEntity.ok(gymFacade.updateTraineeProfile(authUsername, authPassword, request));
    }

    @DeleteMapping("/{username}")
    @Operation(summary = "Delete Trainee Profile", description = "Hard-deletes trainee profile and cascades trainings")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainee deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<Void> deleteTraineeProfile(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username
    ) {
        gymFacade.deleteTraineeProfile(authUsername, authPassword, username);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{username}/unassigned-trainers")
    @Operation(summary = "Get Unassigned Active Trainers", description = "Lists active trainers not assigned to the trainee")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<List<TrainerSummaryResponse>> getNotAssignedTrainers(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username
    ) {
        return ResponseEntity.ok(gymFacade.getNotAssignedTrainers(authUsername, authPassword, username));
    }

    @PutMapping("/{username}/trainers")
    @Operation(summary = "Update Trainee's Trainer List", description = "Replaces the trainee's assigned trainers list")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainers list updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "404", description = "Trainer not found")
    })
    public ResponseEntity<List<TrainerSummaryResponse>> updateTraineeTrainers(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username,
            @Valid @RequestBody UpdateTraineeTrainersRequest request
    ) {
        if (!username.equals(request.traineeUsername())) {
            throw new ValidationException("Path username and body traineeUsername must match");
        }
        return ResponseEntity.ok(
                gymFacade.updateTraineeTrainers(authUsername, authPassword, username, request.trainerUsernames())
        );
    }

    @GetMapping("/{username}/trainings")
    @Operation(summary = "Get Trainee Trainings List", description = "Retrieves trainee trainings filtered by optional criteria")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trainings retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<List<TraineeTrainingResponse>> getTraineeTrainings(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username,
            @RequestParam(value = "periodFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodFrom,
            @RequestParam(value = "periodTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate periodTo,
            @RequestParam(value = "trainerName", required = false) String trainerName,
            @RequestParam(value = "trainingType", required = false) String trainingType
    ) {
        return ResponseEntity.ok(
                gymFacade.getTraineeTrainings(authUsername, authPassword, username, periodFrom, periodTo, trainerName, trainingType)
        );
    }

    @PatchMapping("/{username}/status")
    @Operation(summary = "Activate/De-Activate Trainee", description = "Non-idempotent status toggle for trainee profile")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status changed"),
            @ApiResponse(responseCode = "400", description = "Already in target state or invalid request"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<Void> activateOrDeactivateTrainee(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @PathVariable("username") String username,
            @Valid @RequestBody ActivateUserRequest request
    ) {
        if (!username.equals(request.username())) {
            throw new ValidationException("Path username and body username must match");
        }
        gymFacade.setTraineeActiveStatus(authUsername, authPassword, username, request.isActive());
        return ResponseEntity.ok().build();
    }
}
