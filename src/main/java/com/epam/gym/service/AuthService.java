package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.UserDao;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.User;
import com.epam.gym.exception.AuthenticationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;


    public AuthService(
            TraineeDao traineeDao,
            TrainerDao trainerDao,
            UserDao userDao,
            PasswordEncoder passwordEncoder
    ) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    public String hashPassword(String rawPassword) {
        return passwordEncoder.encode(rawPassword);
    }

    private boolean matchesPassword(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }
        return passwordEncoder.matches(rawPassword, storedPassword);
    }

    @Transactional(readOnly = true)
    public void login(String username, String password) {
        log.debug("Authenticating user login: {}", username);
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !matchesPassword(password, user.getPassword())) {
            log.warn("Login failed for user: {}", username);
            throw new AuthenticationException("Invalid username or password");
        }
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !matchesPassword(oldPassword, user.getPassword())) {
            throw new AuthenticationException("Invalid username or old password");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        log.info("Password updated for user: {}", username);
    }

    @Transactional(readOnly = true)
    public Trainee authenticateTrainee(String username, String password) {
        log.debug("Authenticating trainee: {}", username);
        Trainee trainee = traineeDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid trainee username or password"));
        if (!Boolean.TRUE.equals(trainee.getUser().getIsActive())
                || !matchesPassword(password, trainee.getUser().getPassword())) {
            log.warn("Authentication failed for trainee: {}", username);
            throw new AuthenticationException("Invalid trainee username or password");
        }
        return trainee;
    }

    @Transactional(readOnly = true)
    public Trainer authenticateTrainer(String username, String password) {
        log.debug("Authenticating trainer: {}", username);
        Trainer trainer = trainerDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid trainer username or password"));
        if (!Boolean.TRUE.equals(trainer.getUser().getIsActive())
                || !matchesPassword(password, trainer.getUser().getPassword())) {
            log.warn("Authentication failed for trainer: {}", username);
            throw new AuthenticationException("Invalid trainer username or password");
        }
        return trainer;
    }

    @Transactional(readOnly = true)
    public void authenticateAnyParticipant(String username, String password) {
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !matchesPassword(password, user.getPassword())) {
            throw new AuthenticationException("Invalid username or password");
        }
    }
}
