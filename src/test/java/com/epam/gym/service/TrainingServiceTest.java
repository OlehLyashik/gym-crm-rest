package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.request.AddTrainingRequest;
import com.epam.gym.entity.*;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.DtoMapper;
import com.epam.gym.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceTest {

    @Mock
    private TrainingDao trainingDao;

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TrainingTypeDao trainingTypeDao;

    @Mock
    private AuthService authService;

    private TrainingService trainingService;

    @BeforeEach
    void setUp() {
        trainingService = new TrainingService(
                trainingDao, traineeDao, trainerDao, trainingTypeDao, authService, new DtoMapper()
        );
    }

    @Test
    void addTraining_shouldSaveAndLinkTrainer() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass1", true));

        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "pass2", true));
        trainer.setSpecialization(new TrainingType(1L, "Fitness"));

        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("John.Doe")).thenReturn(Optional.of(trainer));
        when(trainingDao.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        trainingService.addTraining(
                "Oleh.Liashyk", "pass1",
                new AddTrainingRequest("Oleh.Liashyk", "John.Doe", "Morning Cardio", LocalDate.of(2026, 12, 4), 60)
        );

        assertTrue(trainee.getTrainers().contains(trainer));
        verify(trainingDao).save(any(Training.class));

        assertThrows(ValidationException.class, () -> trainingService.addTraining(
                "Stranger", "pass",
                new AddTrainingRequest("Oleh.Liashyk", "John.Doe", "Morning Cardio", LocalDate.now(), 60)
        ));
    }

    @Test
    void getTrainingsAndTypes_shouldReturnMappedDtos() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass1", true));
        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "pass2", true));
        TrainingType type = new TrainingType(1L, "Fitness");
        trainer.setSpecialization(type);

        Training tr = new Training();
        tr.setTrainee(trainee);
        tr.setTrainer(trainer);
        tr.setTrainingName("Session");
        tr.setTrainingType(type);
        tr.setTrainingDate(LocalDate.of(2026, 12, 4));
        tr.setTrainingDuration(45);

        when(authService.authenticateTrainee("Oleh.Liashyk", "pass1")).thenReturn(trainee);
        when(trainingDao.findTraineeTrainingsByCriteria("Oleh.Liashyk", null, null, null, null))
                .thenReturn(List.of(tr));
        assertEquals(1, trainingService.getTraineeTrainings(
                "Oleh.Liashyk", "pass1", "Oleh.Liashyk", null, null, null, null
        ).size());

        when(authService.authenticateTrainer("John.Doe", "pass2")).thenReturn(trainer);
        when(trainingDao.findTrainerTrainingsByCriteria("John.Doe", null, null, null))
                .thenReturn(List.of(tr));
        assertEquals(1, trainingService.getTrainerTrainings(
                "John.Doe", "pass2", "John.Doe", null, null, null
        ).size());

        when(trainingTypeDao.findAll()).thenReturn(List.of(type));
        assertEquals(1, trainingService.getAllTrainingTypes().size());
    }

    @Test
    void addTraining_shouldThrowWhenInvalidFieldsOrNotParticipantOrMissingEntities() {
        doNothing().when(authService).authenticateAnyParticipant("Oleh.Liashyk", "pass");

        assertThrows(ValidationException.class, () -> trainingService.addTraining(
                "Oleh.Liashyk", "pass",
                new AddTrainingRequest("Oleh.Liashyk", "John.Doe", " ", LocalDate.now(), 30)));

        assertThrows(ValidationException.class, () -> trainingService.addTraining(
                "Oleh.Liashyk", "pass",
                new AddTrainingRequest("Someone.Else", "John.Doe", "Cardio", LocalDate.now(), 30)));

        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> trainingService.addTraining(
                "Oleh.Liashyk", "pass",
                new AddTrainingRequest("Oleh.Liashyk", "John.Doe", "Cardio", LocalDate.now(), 30)));
    }

    @Test
    void getTrainings_shouldRejectDifferentUser() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass", true));
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        assertThrows(ValidationException.class, () -> trainingService.getTraineeTrainings(
                "Oleh.Liashyk", "pass", "Other.Trainee", null, null, null, null));
    }

    @Test
    void addTraining_shouldThrowWhenTrainerNotFound() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass1", true));

        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Missing.Trainer")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> trainingService.addTraining(
                "Oleh.Liashyk", "pass1",
                new AddTrainingRequest("Oleh.Liashyk", "Missing.Trainer", "Cardio", LocalDate.of(2026, 12, 7), 45)
        ));
    }

    @Test
    void getTrainerTrainings_shouldRejectDifferentTrainer() {
        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "pass2", true));
        when(authService.authenticateTrainer("John.Doe", "pass2")).thenReturn(trainer);

        assertThrows(ValidationException.class, () -> trainingService.getTrainerTrainings(
                "John.Doe", "pass2", "Other.Trainer", null, null, null
        ));
    }
}
