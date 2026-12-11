package com.epam.gym.controller;

import com.epam.gym.dto.request.AddTrainingRequest;
import com.epam.gym.dto.response.TrainingTypeResponse;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TrainingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Trainings", description = "Training creation and constant training types lookup")
public class TrainingController {

    private final TrainingService trainingService;
    private final AuthService authService;

    public TrainingController(TrainingService trainingService, AuthService authService) {
        this.trainingService = trainingService;
        this.authService = authService;
    }

    @PostMapping("/trainings")
    @Operation(summary = "Add Training", description = "Creates a new training session between trainee and trainer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden"),
            @ApiResponse(responseCode = "404", description = "Trainee or Trainer not found")
    })
    public ResponseEntity<Void> addTraining(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody AddTrainingRequest request
    ) {
        var creds = AuthHeaderParser.parse(authorization);
        trainingService.addTraining(creds.username(), creds.password(), request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/training-types")
    @Operation(summary = "Get Training Types", description = "Retrieves constant list of available training types")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(
            @RequestHeader("Authorization") String authorization
    ) {
        var creds = AuthHeaderParser.parse(authorization);
        authService.authenticateAnyParticipant(creds.username(), creds.password());
        return ResponseEntity.ok(trainingService.getAllTrainingTypes());
    }
}
