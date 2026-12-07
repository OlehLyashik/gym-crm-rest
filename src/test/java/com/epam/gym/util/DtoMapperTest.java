package com.epam.gym.util;

import com.epam.gym.dto.response.*;
import com.epam.gym.entity.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DtoMapperTest {

    private final DtoMapper mapper = new DtoMapper();

    @Test
    void shouldMapTraineeAndTrainerProfilesWithSortedLists() {
        TrainingType yoga = new TrainingType(2L, "Yoga");
        TrainingType fitness = new TrainingType(1L, "Fitness");

        Trainer tr2 = new Trainer();
        tr2.setUser(new User("Zed", "Trainer", "Zed.Trainer", "p", true));
        tr2.setSpecialization(yoga);

        Trainer tr1 = new Trainer();
        tr1.setUser(new User("Ann", "Trainer", "Ann.Trainer", "p", true));
        tr1.setSpecialization(fitness);

        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "p", true));
        trainee.setDateOfBirth(LocalDate.of(1992, 1, 1));
        trainee.setAddress("Varash");
        trainee.setTrainers(Set.of(tr2, tr1));

        TraineeProfileResponse profile = mapper.toTraineeProfile(trainee);
        assertEquals("Oleh", profile.firstName());
        assertEquals("Varash", profile.address());
        assertEquals(List.of("Ann.Trainer", "Zed.Trainer"),
                profile.trainers().stream().map(TrainerSummaryResponse::username).toList());

        UpdateTraineeProfileResponse updated = mapper.toUpdateTraineeProfile(trainee);
        assertEquals("Oleh.Liashyk", updated.username());
        assertEquals(2, updated.trainers().size());

        tr1.setTrainees(Set.of(trainee));
        TrainerProfileResponse trainerProfile = mapper.toTrainerProfile(tr1);
        assertEquals("Ann", trainerProfile.firstName());
        assertEquals("Fitness", trainerProfile.specializationName());
        assertEquals(1, trainerProfile.trainees().size());

        UpdateTrainerProfileResponse updatedTrainer = mapper.toUpdateTrainerProfile(tr1);
        assertEquals("Ann.Trainer", updatedTrainer.username());
    }

    @Test
    void shouldMapTrainingsAndTrainingTypes() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "p", true));

        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "p", true));

        TrainingType type = new TrainingType(1L, "Fitness");

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName("Full Body");
        training.setTrainingType(type);
        training.setTrainingDate(LocalDate.of(2026, 12, 7));
        training.setTrainingDuration(50);

        TraineeTrainingResponse forTrainee = mapper.toTraineeTraining(training);
        assertEquals("John Doe", forTrainee.trainerName());
        assertEquals("Fitness", forTrainee.trainingType());
        assertEquals(50, forTrainee.trainingDuration());

        TrainerTrainingResponse forTrainer = mapper.toTrainerTraining(training);
        assertEquals("Oleh Liashyk", forTrainer.traineeName());
        assertEquals("Full Body", forTrainer.trainingName());

        TrainingTypeResponse typeDto = mapper.toTrainingType(type);
        assertEquals(1L, typeDto.id());
        assertEquals("Fitness", typeDto.trainingType());
    }

    @Test
    void shouldMapProfilesWithMultipleItemsSortedAndTrainings() {
        DtoMapper mapper = new DtoMapper();

        TrainingType type = new TrainingType(1L, "Fitness");

        User u1 = new User("Zara", "Test", "Zara.Test", "p1", true);
        Trainer tr1 = new Trainer();
        tr1.setUser(u1);
        tr1.setSpecialization(type);

        User u2 = new User("Adam", "Test", "Adam.Test", "p2", true);
        Trainer tr2 = new Trainer();
        tr2.setUser(u2);
        tr2.setSpecialization(type);

        User traineeUser = new User("Oleh", "Liashyk", "Oleh.Liashyk", "p3", true);
        Trainee trainee = new Trainee();
        trainee.setUser(traineeUser);
        trainee.setTrainers(new java.util.HashSet<>(java.util.List.of(tr1, tr2)));

        var profile = mapper.toTraineeProfile(trainee);
        assertEquals(2, profile.trainers().size());
        assertEquals("Adam.Test", profile.trainers().get(0).username());

        var updatedProfile = mapper.toUpdateTraineeProfile(trainee);
        assertEquals("Adam.Test", updatedProfile.trainers().get(0).username());

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(tr2);
        training.setTrainingName("Workout");
        training.setTrainingType(type);
        training.setTrainingDate(java.time.LocalDate.of(2026, 12, 7));
        training.setTrainingDuration(50);

        assertEquals("Adam Test", mapper.toTraineeTraining(training).trainerName());
        assertEquals("Oleh Liashyk", mapper.toTrainerTraining(training).traineeName());
        assertEquals("Fitness", mapper.toTrainingType(type).trainingType());
    }
}