package com.epam.gym.controller;

import com.epam.gym.exception.AccessDeniedException;
import com.epam.gym.dto.request.ChangePasswordRequest;
import com.epam.gym.service.AuthService;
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

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    @Operation(summary = "User login", description = "Authenticates a trainee or trainer using HTTP Basic Authorization header")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication successful"),
            @ApiResponse(responseCode = "400", description = "Invalid request body"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials or inactive account"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<Void> login(@RequestHeader("Authorization") String authorization) {
        var creds = AuthHeaderParser.parse(authorization);
        authService.login(creds.username(), creds.password());
        return ResponseEntity.ok().build();
    }

    @PutMapping("/login")
    @Operation(summary = "Change password", description = "Changes user password after verifying old password")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Password updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request body"),
            @ApiResponse(responseCode = "401", description = "Invalid username or old password"),
            @ApiResponse(responseCode = "403", description = "Access forbidden")
    })
    public ResponseEntity<Void> changeLogin(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        var creds = AuthHeaderParser.parse(authorization);
        if (!creds.username().equals(request.username())) {
            throw new AccessDeniedException("Cannot change password for another user");
        }
        authService.changePassword(request.username(), request.oldPassword(), request.newPassword());
        return ResponseEntity.ok().build();
    }
}
