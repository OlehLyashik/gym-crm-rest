package com.epam.gym.dto.response;

public record TrainerSummaryResponse(
        String username,
        String firstName,
        String lastName,
        Long specializationId,
        String specializationName
) {
}
