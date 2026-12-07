package com.epam.gym.dto.response;

import java.util.List;

public record TrainerProfileResponse(
        String firstName,
        String lastName,
        Long specializationId,
        String specializationName,
        Boolean isActive,
        List<TraineeSummaryResponse> trainees
) {
}
