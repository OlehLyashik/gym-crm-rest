package com.epam.gym.dto.response;

import java.util.List;

public record UpdateTrainerProfileResponse(
        String username,
        String firstName,
        String lastName,
        Long specializationId,
        String specializationName,
        Boolean isActive,
        List<TraineeSummaryResponse> trainees
) {
}
