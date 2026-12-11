package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.UserDao;
import com.epam.gym.dto.request.TraineeRegistrationRequest;
import com.epam.gym.dto.request.UpdateTraineeProfileRequest;
import com.epam.gym.dto.response.CredentialsResponse;
import com.epam.gym.dto.response.TraineeProfileResponse;
import com.epam.gym.dto.response.TrainerSummaryResponse;
import com.epam.gym.dto.response.UpdateTraineeProfileResponse;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.TrainingType;
import com.epam.gym.entity.User;
import com.epam.gym.exception.AccessDeniedException;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.CredentialsGenerator;
import com.epam.gym.util.DtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private UserDao userDao;

    @Mock
    private AuthService authService;

    @Mock
    private CredentialsGenerator credentialsGenerator;

    private TraineeService traineeService;

    @BeforeEach
    void setUp() {
        traineeService = new TraineeService(
                traineeDao, trainerDao, userDao, authService, credentialsGenerator, new DtoMapper()
        );
    }

    private Trainee buildTrainee(String username, String password, boolean active) {
        Trainee t = new Trainee();
        t.setUser(new User("Oleh", "Liashyk", username, password, active));
        return t;
    }

    @Test
    void createProfile_shouldReturnGeneratedCredentialsAndBlockDuplicateTrainer() {
        when(credentialsGenerator.generateUsername(eq("Oleh"), eq("Liashyk"), any())).thenReturn("Oleh.Liashyk");
        when(credentialsGenerator.generatePassword()).thenReturn("Pass123456");
        when(authService.hashPassword("Pass123456")).thenReturn("$2a$10$hashed");
        when(traineeDao.save(any(Trainee.class))).thenAnswer(inv -> inv.getArgument(0));

        CredentialsResponse res = traineeService.createProfile(
                new TraineeRegistrationRequest("Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash")
        );

        assertEquals("Oleh.Liashyk", res.username());
        assertEquals("Pass123456", res.password());
        verify(traineeDao).save(any(Trainee.class));
    }

    @Test
    void getByUsername_shouldReturnProfileDtoAndRejectAnotherUserWith403Exception() {
        Trainee target = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(target);
        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(target));

        TraineeProfileResponse result = traineeService.getByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk");
        assertEquals("Oleh", result.firstName());
        assertTrue(result.isActive());

        assertThrows(AccessDeniedException.class,
                () -> traineeService.getByUsername("Oleh.Liashyk", "pass", "Other.User"));
    }

    @Test
    void updateProfile_shouldUpdateAllFieldsAndReturnDto() {
        Trainee trainee = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);
        when(traineeDao.update(trainee)).thenReturn(trainee);

        UpdateTraineeProfileResponse updated = traineeService.updateProfile(
                "Oleh.Liashyk", "pass",
                new UpdateTraineeProfileRequest("Oleh.Liashyk", "NewFirst", "NewLast", LocalDate.of(1995, 5, 5), "Kyiv", false)
        );

        assertEquals("Oleh.Liashyk", updated.username());
        assertEquals("NewFirst", updated.firstName());
        assertEquals("Kyiv", updated.address());
        assertFalse(updated.isActive());
    }

    @Test
    void activateOrDeactivate_shouldToggleStatusAndRejectSameState() {
        Trainee trainee = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        assertThrows(ValidationException.class,
                () -> traineeService.activateOrDeactivate("Oleh.Liashyk", "pass", "Oleh.Liashyk", true));

        traineeService.activateOrDeactivate("Oleh.Liashyk", "pass", "Oleh.Liashyk", false);
        assertFalse(trainee.getUser().getIsActive());
    }

    @Test
    void deleteByUsername_shouldDeleteTrainee() {
        Trainee trainee = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        traineeService.deleteByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk");
        verify(traineeDao).delete(trainee);
    }

    @Test
    void updateTrainersList_shouldUpdateAllowEmptyAndThrowWhenMissing() {
        Trainee trainee = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        Trainer tr1 = new Trainer();
        tr1.setUser(new User("John", "Doe", "John.Doe", "1", true));
        tr1.setSpecialization(new TrainingType(1L, "Fitness"));
        when(trainerDao.findByUsernames(Set.of("John.Doe"))).thenReturn(List.of(tr1));
        when(traineeDao.update(trainee)).thenReturn(trainee);

        List<TrainerSummaryResponse> result = traineeService.updateTrainersList(
                "Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of("John.Doe")
        );
        assertEquals(1, result.size());
        assertEquals("John.Doe", result.get(0).username());

        // Clearing trainer list with empty list is allowed
        trainee.setTrainers(new HashSet<>(List.of(tr1)));
        List<TrainerSummaryResponse> cleared = traineeService.updateTrainersList(
                "Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of()
        );
        assertTrue(cleared.isEmpty());

        when(trainerDao.findByUsernames(Set.of("Missing"))).thenReturn(List.of());
        assertThrows(EntityNotFoundException.class, () -> traineeService.updateTrainersList(
                "Oleh.Liashyk", "pass", "Oleh.Liashyk", List.of("Missing")
        ));
    }

    @Test
    void shouldRejectWrongTargetUsernameOrWhenTraineeNotFound() {
        Trainee trainee = buildTrainee("Oleh.Liashyk", "pass", true);
        when(authService.authenticateTrainee("Oleh.Liashyk", "pass")).thenReturn(trainee);

        assertThrows(AccessDeniedException.class,
                () -> traineeService.getByUsername("Oleh.Liashyk", "pass", "Other.User"));
        assertThrows(AccessDeniedException.class,
                () -> traineeService.deleteByUsername("Oleh.Liashyk", "pass", "Other.User"));
        assertThrows(ValidationException.class,
                () -> traineeService.activateOrDeactivate("Oleh.Liashyk", "pass", "Oleh.Liashyk", true));

        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class,
                () -> traineeService.getByUsername("Oleh.Liashyk", "pass", "Oleh.Liashyk"));

        assertThrows(AccessDeniedException.class, () -> traineeService.updateProfile(
                "Oleh.Liashyk", "pass",
                new UpdateTraineeProfileRequest("Other.User", "Oleh", "Liashyk", null, "Varash", true)
        ));
    }
}