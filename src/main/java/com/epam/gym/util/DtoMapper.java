package com.epam.gym.util;

import com.epam.gym.dto.response.*;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.Training;
import com.epam.gym.entity.TrainingType;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class DtoMapper {

    public TrainerSummaryResponse toTrainerSummary(Trainer trainer) {
        return new TrainerSummaryResponse(
                trainer.getUser().getUsername(),
                trainer.getUser().getFirstName(),
                trainer.getUser().getLastName(),
                trainer.getSpecialization().getId(),
                trainer.getSpecialization().getTrainingTypeName()
        );
    }

    public TraineeSummaryResponse toTraineeSummary(Trainee trainee) {
        return new TraineeSummaryResponse(
                trainee.getUser().getUsername(),
                trainee.getUser().getFirstName(),
                trainee.getUser().getLastName()
        );
    }

    public TraineeProfileResponse toTraineeProfile(Trainee trainee) {
        List<TrainerSummaryResponse> trainers = trainee.getTrainers().stream()
                .map(this::toTrainerSummary)
                .sorted(Comparator.comparing(TrainerSummaryResponse::username))
                .toList();
        return new TraineeProfileResponse(
                trainee.getUser().getFirstName(),
                trainee.getUser().getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                trainee.getUser().getIsActive(),
                trainers
        );
    }

    public UpdateTraineeProfileResponse toUpdateTraineeProfile(Trainee trainee) {
        List<TrainerSummaryResponse> trainers = trainee.getTrainers().stream()
                .map(this::toTrainerSummary)
                .sorted(Comparator.comparing(TrainerSummaryResponse::username))
                .toList();
        return new UpdateTraineeProfileResponse(
                trainee.getUser().getUsername(),
                trainee.getUser().getFirstName(),
                trainee.getUser().getLastName(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                trainee.getUser().getIsActive(),
                trainers
        );
    }

    public TrainerProfileResponse toTrainerProfile(Trainer trainer) {
        List<TraineeSummaryResponse> trainees = trainer.getTrainees().stream()
                .map(this::toTraineeSummary)
                .sorted(Comparator.comparing(TraineeSummaryResponse::username))
                .toList();
        return new TrainerProfileResponse(
                trainer.getUser().getFirstName(),
                trainer.getUser().getLastName(),
                trainer.getSpecialization().getId(),
                trainer.getSpecialization().getTrainingTypeName(),
                trainer.getUser().getIsActive(),
                trainees
        );
    }

    public UpdateTrainerProfileResponse toUpdateTrainerProfile(Trainer trainer) {
        List<TraineeSummaryResponse> trainees = trainer.getTrainees().stream()
                .map(this::toTraineeSummary)
                .sorted(Comparator.comparing(TraineeSummaryResponse::username))
                .toList();
        return new UpdateTrainerProfileResponse(
                trainer.getUser().getUsername(),
                trainer.getUser().getFirstName(),
                trainer.getUser().getLastName(),
                trainer.getSpecialization().getId(),
                trainer.getSpecialization().getTrainingTypeName(),
                trainer.getUser().getIsActive(),
                trainees
        );
    }

    public TraineeTrainingResponse toTraineeTraining(Training training) {
        String trainerFullName = training.getTrainer().getUser().getFirstName() + " " +
                training.getTrainer().getUser().getLastName();
        return new TraineeTrainingResponse(
                training.getTrainingName(),
                training.getTrainingDate(),
                training.getTrainingType().getTrainingTypeName(),
                training.getTrainingDuration(),
                trainerFullName
        );
    }

    public TrainerTrainingResponse toTrainerTraining(Training training) {
        String traineeFullName = training.getTrainee().getUser().getFirstName() + " " +
                training.getTrainee().getUser().getLastName();
        return new TrainerTrainingResponse(
                training.getTrainingName(),
                training.getTrainingDate(),
                training.getTrainingType().getTrainingTypeName(),
                training.getTrainingDuration(),
                traineeFullName
        );
    }

    public TrainingTypeResponse toTrainingType(TrainingType type) {
        return new TrainingTypeResponse(type.getId(), type.getTrainingTypeName());
    }
}
