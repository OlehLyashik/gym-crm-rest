package com.epam.gym.controller;

import com.epam.gym.dto.request.ChangePasswordRequest;
import com.epam.gym.facade.GymFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login and password management endpoints")
public class AuthController {

    private final GymFacade gymFacade;

    public AuthController(GymFacade gymFacade) {
        this.gymFacade = gymFacade;
    }

    @GetMapping("/login")
    @Operation(summary = "User login", description = "Authenticates a trainee or trainer using username and password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication successful"),
            @ApiResponse(responseCode = "400", description = "Missing required query parameters"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or inactive account")
    })
    public ResponseEntity<Void> login(
            @RequestParam("username") String username,
            @RequestParam("password") String password
    ) {
        gymFacade.login(username, password);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/login")
    @Operation(summary = "Change password", description = "Changes user password after verifying old password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request body"),
            @ApiResponse(responseCode = "401", description = "Invalid username or old password")
    })
    public ResponseEntity<Void> changeLogin(@Valid @RequestBody ChangePasswordRequest request) {
        gymFacade.changePassword(request);
        return ResponseEntity.ok().build();
    }
}
