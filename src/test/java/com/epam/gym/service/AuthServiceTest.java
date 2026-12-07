package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.UserDao;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.User;
import com.epam.gym.exception.AuthenticationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private UserDao userDao;

    @InjectMocks
    private AuthService authService;

    @Test
    void login_shouldSucceedWhenActiveAndPasswordMatches() {
        User user = new User("Oleh", "Liashyk", "Oleh.Liashyk", "secret1234", true);
        when(userDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> authService.login("Oleh.Liashyk", "secret1234"));
        assertThrows(AuthenticationException.class, () -> authService.login("Oleh.Liashyk", "wrong"));
        assertThrows(AuthenticationException.class, () -> authService.login(null, "secret1234"));

        user.setIsActive(false);
        assertThrows(AuthenticationException.class, () -> authService.login("Oleh.Liashyk", "secret1234"));
    }

    @Test
    void changePassword_shouldUpdateUserPassword() {
        User user = new User("Oleh", "Liashyk", "Oleh.Liashyk", "oldPass", true);
        when(userDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(user));

        authService.changePassword("Oleh.Liashyk", "oldPass", "newPass123");
        assertEquals("newPass123", user.getPassword());

        assertThrows(AuthenticationException.class,
                () -> authService.changePassword("Oleh.Liashyk", "wrong", "newPass"));
        assertThrows(AuthenticationException.class,
                () -> authService.changePassword("Oleh.Liashyk", "newPass123", " "));
    }

    @Test
    void authenticateTrainee_shouldReturnTraineeWhenValid() {
        Trainee trainee = new Trainee();
        trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "secret1234", true));
        when(traineeDao.findByUsername("Oleh.Liashyk")).thenReturn(Optional.of(trainee));

        assertSame(trainee, authService.authenticateTrainee("Oleh.Liashyk", "secret1234"));
        assertThrows(AuthenticationException.class, () -> authService.authenticateTrainee("Oleh.Liashyk", "bad"));
    }

    @Test
    void authenticateTrainer_shouldReturnTrainerWhenValid() {
        Trainer trainer = new Trainer();
        trainer.setUser(new User("John", "Doe", "John.Doe", "pass123456", true));
        when(trainerDao.findByUsername("John.Doe")).thenReturn(Optional.of(trainer));

        assertSame(trainer, authService.authenticateTrainer("John.Doe", "pass123456"));
        assertThrows(AuthenticationException.class, () -> authService.authenticateTrainer("John.Doe", "bad"));
    }

    @Test
    void authenticateAnyParticipant_shouldValidateUser() {
        User user = new User("John", "Doe", "John.Doe", "pass123456", true);
        when(userDao.findByUsername("John.Doe")).thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> authService.authenticateAnyParticipant("John.Doe", "pass123456"));
        assertThrows(AuthenticationException.class, () -> authService.authenticateAnyParticipant("John.Doe", "wrong"));
    }

    @Test
    void login_shouldThrowWhenNullOrInactive() {
        assertThrows(AuthenticationException.class, () -> authService.login(null, "pass"));
        assertThrows(AuthenticationException.class, () -> authService.login("user", null));

        User inactive = new User("A", "B", "user", "pass", false);
        when(userDao.findByUsername("user")).thenReturn(Optional.of(inactive));
        assertThrows(AuthenticationException.class, () -> authService.login("user", "pass"));
    }

    @Test
    void changePassword_shouldThrowOnInvalidInputOrWrongOldPassword() {
        assertThrows(AuthenticationException.class, () -> authService.changePassword(null, "old", "new"));
        assertThrows(AuthenticationException.class, () -> authService.changePassword("u", "old", "  "));

        User active = new User("A", "B", "u", "old", true);
        when(userDao.findByUsername("u")).thenReturn(Optional.of(active));
        assertThrows(AuthenticationException.class, () -> authService.changePassword("u", "wrong", "new"));
    }

    @Test
    void authenticateTraineeAndTrainer_shouldThrowWhenNullOrInactive() {
        assertThrows(AuthenticationException.class, () -> authService.authenticateTrainee(null, "p"));
        assertThrows(AuthenticationException.class, () -> authService.authenticateTrainer("t", null));
        assertThrows(AuthenticationException.class, () -> authService.authenticateAnyParticipant(null, "p"));
    }
}
