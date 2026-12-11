package com.epam.gym.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record UpdateTraineeTrainersRequest(
        @NotBlank(message = "Trainee username is required")
        String traineeUsername,
        @NotNull(message = "Trainers list is required")
        List<@NotBlank(message = "Trainer username cannot be blank") String> trainerUsernames
) {
}
