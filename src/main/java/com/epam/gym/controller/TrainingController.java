package com.epam.gym.controller;

import com.epam.gym.dto.request.AddTrainingRequest;
import com.epam.gym.dto.response.TrainingTypeResponse;
import com.epam.gym.facade.GymFacade;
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

    private final GymFacade gymFacade;

    public TrainingController(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @PostMapping("/trainings")
    @Operation(summary = "Add Training", description = "Creates a new training session between trainee and trainer")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failed"),
            @ApiResponse(responseCode = "401", description = "Authentication failed"),
            @ApiResponse(responseCode = "404", description = "Trainee or Trainer not found")
    })
    public ResponseEntity<Void> addTraining(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword,
            @Valid @RequestBody AddTrainingRequest request
    ) {
        gymFacade.addTraining(authUsername, authPassword, request);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/training-types")
    @Operation(summary = "Get Training Types", description = "Retrieves constant list of available training types")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Training types retrieved"),
            @ApiResponse(responseCode = "401", description = "Authentication failed")
    })
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(
            @RequestHeader("X-Auth-Username") String authUsername,
            @RequestHeader("X-Auth-Password") String authPassword
    ) {
        return ResponseEntity.ok(gymFacade.getTrainingTypes(authUsername, authPassword));
    }
}
