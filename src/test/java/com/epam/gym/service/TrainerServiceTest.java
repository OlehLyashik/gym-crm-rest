package com.epam.gym.service;

import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dao.UserDao;
import com.epam.gym.dto.request.TrainerRegistrationRequest;
import com.epam.gym.dto.request.UpdateTrainerProfileRequest;
import com.epam.gym.dto.response.CredentialsResponse;
import com.epam.gym.dto.response.TrainerProfileResponse;
import com.epam.gym.dto.response.UpdateTrainerProfileResponse;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.TrainingType;
import com.epam.gym.entity.User;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.CredentialsGenerator;
import com.epam.gym.util.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TrainingTypeDao trainingTypeDao;

    @Mock
    private UserDao userDao;

    @Mock
    private AuthService authService;

    @Mock
    private CredentialsGenerator credentialsGenerator;

    private TrainerService trainerService;

    @BeforeEach
    void setUp() {
        trainerService = new TrainerService(
                trainerDao, trainingTypeDao, userDao, authService, credentialsGenerator, new DtoMapper()
        );
    }

    private Trainer buildTrainer(String username, String password, boolean active) {
        Trainer t = new Trainer();
        t.setUser(new User("John", "Doe", username, password, active));
        t.setSpecialization(new TrainingType(1L, "Fitness"));
        return t;
    }

    @Test
    void createProfile_shouldReturnGeneratedCredentials() {
        when(trainingTypeDao.findById(1L)).thenReturn(Optional.of(new TrainingType(1L, "Fitness")));
        when(credentialsGenerator.generateUsername(eq("John"), eq("Doe"), any())).thenReturn("John.Doe");
        when(credentialsGenerator.generatePassword()).thenReturn("Secret1234");
        when(trainerDao.save(any(Trainer.class))).thenAnswer(inv -> inv.getArgument(0));

        CredentialsResponse res = trainerService.createProfile(new TrainerRegistrationRequest("John", "Doe", 1L));
        assertEquals("John.Doe", res.username());
        assertEquals("Secret1234", res.password());

        when(trainingTypeDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class,
                () -> trainerService.createProfile(new TrainerRegistrationRequest("John", "Doe", 99L)));
    }

    @Test
    void getAndUpdateProfile_shouldKeepSpecializationReadOnly() {
        Trainer trainer = buildTrainer("John.Doe", "pass", true);
        when(authService.authenticateTrainer("John.Doe", "pass")).thenReturn(trainer);
        when(trainerDao.findByUsername("John.Doe")).thenReturn(Optional.of(trainer));
        when(trainerDao.update(trainer)).thenReturn(trainer);

        TrainerProfileResponse profile = trainerService.getByUsername("John.Doe", "pass", "John.Doe");
        assertEquals("Fitness", profile.specializationName());

        UpdateTrainerProfileResponse updated = trainerService.updateProfile(
                "John.Doe", "pass",
                new UpdateTrainerProfileRequest("John.Doe", "Jane", "Smith", 2L, false)
        );
        assertEquals("Jane", updated.firstName());
        assertEquals("Fitness", updated.specializationName());
        assertFalse(updated.isActive());
    }

    @Test
    void activateOrDeactivate_andGetNotAssigned_shouldWork() {
        Trainer trainer = buildTrainer("John.Doe", "pass", false);
        when(authService.authenticateTrainer("John.Doe", "pass")).thenReturn(trainer);
        assertThrows(ValidationException.class,
                () -> trainerService.activateOrDeactivate("John.Doe", "pass", "John.Doe", false));
        trainerService.activateOrDeactivate("John.Doe", "pass", "John.Doe", true);
        assertTrue(trainer.getUser().getIsActive());

        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass", true));
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);
        when(trainerDao.findNotAssignedToTrainee("Oleh.Liashyk")).thenReturn(List.of(trainer));

        assertEquals(1, trainerService.getNotAssignedToTrainee("Oleh.Liashyk", "pass", "Oleh.Liashyk").size());
    }

    @Test
    void shouldRejectInvalidRegistrationOrAccessDenied() {
        assertThrows(ValidationException.class,
                () -> trainerService.createProfile(new TrainerRegistrationRequest("John", "Doe", null)));

        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass", true));
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        assertThrows(ValidationException.class,
                () -> trainerService.getNotAssignedToTrainee("Oleh.Liashyk", "pass", "Other.Trainee"));
    }

    @Test
    void updateProfileAndActivate_shouldSucceedWhenValid() {
        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "pass", true));
        trainer.setSpecialization(new TrainingType(1L, "Fitness"));
        when(authService.authenticateTrainer("John.Doe", "pass")).thenReturn(trainer);
        when(trainerDao.update(any(Trainer.class))).thenAnswer(inv -> inv.getArgument(0));

        var updated = trainerService.updateProfile(
                "John.Doe", "pass",
                new UpdateTrainerProfileRequest("John.Doe", "John", "Doe", 1L, false)
        );
        assertEquals("John.Doe", updated.username());
        assertFalse(updated.isActive());

        trainerService.activateOrDeactivate("John.Doe", "pass", "John.Doe", true);
        verify(trainerDao, atLeastOnce()).update(trainer);
    }

    @Test
    void shouldThrowWhenTrainerNotFoundOrInvalidUpdateFields() {
        Trainer trainer = buildTrainer("John.Doe", "pass", true);
        when(authService.authenticateTrainer("John.Doe", "pass")).thenReturn(trainer);

        assertThrows(ValidationException.class,
                () -> trainerService.getByUsername("John.Doe", "pass", "Other.Trainer"));

        when(trainerDao.findByUsername("John.Doe")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class,
                () -> trainerService.getByUsername("John.Doe", "pass", "John.Doe"));

        assertThrows(ValidationException.class, () -> trainerService.updateProfile(
                "John.Doe", "pass",
                new UpdateTrainerProfileRequest("Other.Trainer", "John", "Doe", 1L, true)
        ));

        assertThrows(ValidationException.class, () -> trainerService.updateProfile(
                "John.Doe", "pass",
                new UpdateTrainerProfileRequest("John.Doe", "John", " ", 1L, true)
        ));

        assertThrows(ValidationException.class, () -> trainerService.updateProfile(
                "John.Doe", "pass",
                new UpdateTrainerProfileRequest("John.Doe", "John", "Doe", 1L, null)
        ));
    }
}
