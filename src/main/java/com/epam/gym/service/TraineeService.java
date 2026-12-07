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
import com.epam.gym.entity.User;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.CredentialsGenerator;
import com.epam.gym.util.DtoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TraineeService {

    private static final Logger log = LoggerFactory.getLogger(TraineeService.class);

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final UserDao userDao;
    private final AuthService authService;
    private final CredentialsGenerator credentialsGenerator;
    private final DtoMapper dtoMapper;

    public TraineeService(
            TraineeDao traineeDao,
            TrainerDao trainerDao,
            UserDao userDao,
            AuthService authService,
            CredentialsGenerator credentialsGenerator,
            DtoMapper dtoMapper
    ) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.userDao = userDao;
        this.authService = authService;
        this.credentialsGenerator = credentialsGenerator;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public CredentialsResponse createProfile(TraineeRegistrationRequest request) {
        validateName(request.firstName(), "First name");
        validateName(request.lastName(), "Last name");

        String username = credentialsGenerator.generateUsername(request.firstName(), request.lastName(), userDao::existsByUsername);
        String password = credentialsGenerator.generatePassword();

        User user = new User(request.firstName().trim(), request.lastName().trim(), username, password, true);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        trainee.setDateOfBirth(request.dateOfBirth());
        trainee.setAddress(request.address());

        traineeDao.save(trainee);
        log.info("Created Trainee profile with username: {}", username);
        return new CredentialsResponse(username, password);
    }

    @Transactional(readOnly = true)
    public TraineeProfileResponse getByUsername(String authUsername, String authPassword, String targetUsername) {
        Trainee authenticated = authService.authenticateTrainee(authUsername, authPassword);
        if (targetUsername == null || !authenticated.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to another trainee profile");
        }
        Trainee trainee = traineeDao.findByUsername(targetUsername)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + targetUsername));
        return dtoMapper.toTraineeProfile(trainee);
    }

    @Transactional
    public UpdateTraineeProfileResponse updateProfile(
            String authUsername,
            String authPassword,
            UpdateTraineeProfileRequest request
    ) {
        Trainee trainee = authService.authenticateTrainee(authUsername, authPassword);
        if (!trainee.getUser().getUsername().equals(request.username())) {
            throw new ValidationException("Username cannot be changed or does not match authenticated user");
        }
        validateName(request.firstName(), "First name");
        validateName(request.lastName(), "Last name");
        if (request.isActive() == null) {
            throw new ValidationException("isActive is required");
        }

        User user = trainee.getUser();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setIsActive(request.isActive());
        trainee.setDateOfBirth(request.dateOfBirth());
        trainee.setAddress(request.address());

        Trainee updated = traineeDao.update(trainee);
        log.info("Updated Trainee profile: {}", authUsername);
        return dtoMapper.toUpdateTraineeProfile(updated);
    }

    @Transactional
    public void activateOrDeactivate(String authUsername, String authPassword, String targetUsername, boolean active) {
        Trainee trainee = authService.authenticateTrainee(authUsername, authPassword);
        if (!trainee.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to modify another trainee status");
        }
        Boolean current = trainee.getUser().getIsActive();
        if (Objects.equals(current, active)) {
            throw new ValidationException("Trainee is already in state isActive=" + active);
        }
        trainee.getUser().setIsActive(active);
        traineeDao.update(trainee);
        log.info("Changed trainee {} isActive status to {}", authUsername, active);
    }

    @Transactional
    public void deleteByUsername(String authUsername, String authPassword, String targetUsername) {
        Trainee trainee = authService.authenticateTrainee(authUsername, authPassword);
        if (!trainee.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to delete another trainee profile");
        }
        traineeDao.delete(trainee);
        log.info("Hard-deleted Trainee profile and cascaded trainings for username: {}", authUsername);
    }

    @Transactional
    public List<TrainerSummaryResponse> updateTrainersList(
            String authUsername,
            String authPassword,
            String targetUsername,
            List<String> trainerUsernamesList
    ) {
        Trainee trainee = authService.authenticateTrainee(authUsername, authPassword);
        if (!trainee.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to update another trainee's trainers");
        }
        if (trainerUsernamesList == null || trainerUsernamesList.isEmpty()) {
            throw new ValidationException("Trainers list cannot be empty");
        }

        Set<String> trainerUsernames = new HashSet<>(trainerUsernamesList);
        List<Trainer> trainers = trainerDao.findByUsernames(trainerUsernames);
        if (trainers.size() != trainerUsernames.size()) {
            Set<String> foundUsernames = trainers.stream()
                    .map(t -> t.getUser().getUsername())
                    .collect(Collectors.toSet());
            List<String> missing = trainerUsernames.stream()
                    .filter(u -> !foundUsernames.contains(u))
                    .toList();
            throw new EntityNotFoundException("Trainers not found: " + missing);
        }

        trainee.setTrainers(new HashSet<>(trainers));
        Trainee updated = traineeDao.update(trainee);
        log.info("Updated trainers list for trainee: {}", authUsername);
        return dtoMapper.toUpdateTraineeProfile(updated).trainers();
    }

    private void validateName(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required");
        }
    }
}
