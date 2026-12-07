package com.epam.gym.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ActivateUserRequest(
        @NotBlank(message = "Username is required")
        String username,
        @NotNull(message = "isActive is required")
        Boolean isActive
) {
}
