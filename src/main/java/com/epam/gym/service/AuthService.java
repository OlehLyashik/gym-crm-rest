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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final UserDao userDao;

    public AuthService(TraineeDao traineeDao, TrainerDao trainerDao, UserDao userDao) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.userDao = userDao;
    }

    @Transactional(readOnly = true)
    public void login(String username, String password) {
        log.debug("Authenticating user login: {}", username);
        if (username == null || password == null) {
            throw new AuthenticationException("Invalid username or password");
        }
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !password.equals(user.getPassword())) {
            log.warn("Login failed for user: {}", username);
            throw new AuthenticationException("Invalid username or password");
        }
    }

    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        if (username == null || oldPassword == null || newPassword == null || newPassword.isBlank()) {
            throw new AuthenticationException("Invalid credentials or blank new password");
        }
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !oldPassword.equals(user.getPassword())) {
            throw new AuthenticationException("Invalid username or old password");
        }
        user.setPassword(newPassword);
        log.info("Password updated for user: {}", username);
    }

    @Transactional(readOnly = true)
    public Trainee authenticateTrainee(String username, String password) {
        log.debug("Authenticating trainee: {}", username);
        if (username == null || password == null) {
            throw new AuthenticationException("Invalid trainee username or password");
        }
        Trainee trainee = traineeDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid trainee username or password"));
        if (!Boolean.TRUE.equals(trainee.getUser().getIsActive())
                || !password.equals(trainee.getUser().getPassword())) {
            log.warn("Authentication failed for trainee: {}", username);
            throw new AuthenticationException("Invalid trainee username or password");
        }
        return trainee;
    }

    @Transactional(readOnly = true)
    public Trainer authenticateTrainer(String username, String password) {
        log.debug("Authenticating trainer: {}", username);
        if (username == null || password == null) {
            throw new AuthenticationException("Invalid trainer username or password");
        }
        Trainer trainer = trainerDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid trainer username or password"));
        if (!Boolean.TRUE.equals(trainer.getUser().getIsActive())
                || !password.equals(trainer.getUser().getPassword())) {
            log.warn("Authentication failed for trainer: {}", username);
            throw new AuthenticationException("Invalid trainer username or password");
        }
        return trainer;
    }

    @Transactional(readOnly = true)
    public void authenticateAnyParticipant(String username, String password) {
        if (username == null || password == null) {
            throw new AuthenticationException("Invalid username or password");
        }
        User user = userDao.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("Invalid username or password"));
        if (!Boolean.TRUE.equals(user.getIsActive()) || !password.equals(user.getPassword())) {
            throw new AuthenticationException("Invalid username or password");
        }
    }
}
