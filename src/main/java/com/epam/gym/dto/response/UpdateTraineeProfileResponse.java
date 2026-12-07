package com.epam.gym.dto.response;

import java.time.LocalDate;
import java.util.List;

public record UpdateTraineeProfileResponse(
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        Boolean isActive,
        List<TrainerSummaryResponse> trainers
) {
}
