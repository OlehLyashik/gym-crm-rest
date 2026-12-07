package com.epam.gym.service;

import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dao.UserDao;
import com.epam.gym.dto.request.TrainerRegistrationRequest;
import com.epam.gym.dto.request.UpdateTrainerProfileRequest;
import com.epam.gym.dto.response.CredentialsResponse;
import com.epam.gym.dto.response.TrainerProfileResponse;
import com.epam.gym.dto.response.TrainerSummaryResponse;
import com.epam.gym.dto.response.UpdateTrainerProfileResponse;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.TrainingType;
import com.epam.gym.entity.User;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.CredentialsGenerator;
import com.epam.gym.util.DtoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class TrainerService {

    private static final Logger log = LoggerFactory.getLogger(TrainerService.class);

    private final TrainerDao trainerDao;
    private final TrainingTypeDao trainingTypeDao;
    private final UserDao userDao;
    private final AuthService authService;
    private final CredentialsGenerator credentialsGenerator;
    private final DtoMapper dtoMapper;

    public TrainerService(
            TrainerDao trainerDao,
            TrainingTypeDao trainingTypeDao,
            UserDao userDao,
            AuthService authService,
            CredentialsGenerator credentialsGenerator,
            DtoMapper dtoMapper
    ) {
        this.trainerDao = trainerDao;
        this.trainingTypeDao = trainingTypeDao;
        this.userDao = userDao;
        this.authService = authService;
        this.credentialsGenerator = credentialsGenerator;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public CredentialsResponse createProfile(TrainerRegistrationRequest request) {
        validateName(request.firstName(), "First name");
        validateName(request.lastName(), "Last name");
        if (request.specializationId() == null) {
            throw new ValidationException("Specialization ID is required");
        }

        TrainingType specialization = trainingTypeDao.findById(request.specializationId())
                .orElseThrow(() -> new EntityNotFoundException("TrainingType not found with id: " + request.specializationId()));

        String username = credentialsGenerator.generateUsername(request.firstName(), request.lastName(), userDao::existsByUsername);
        String password = credentialsGenerator.generatePassword();

        User user = new User(request.firstName().trim(), request.lastName().trim(), username, password, true);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(specialization);

        trainerDao.save(trainer);
        log.info("Created Trainer profile with username: {}", username);
        return new CredentialsResponse(username, password);
    }

    @Transactional(readOnly = true)
    public TrainerProfileResponse getByUsername(String authUsername, String authPassword, String targetUsername) {
        Trainer authenticated = authService.authenticateTrainer(authUsername, authPassword);
        if (targetUsername == null || !authenticated.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to another trainer profile");
        }
        Trainer trainer = trainerDao.findByUsername(targetUsername)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + targetUsername));
        return dtoMapper.toTrainerProfile(trainer);
    }

    @Transactional
    public UpdateTrainerProfileResponse updateProfile(
            String authUsername,
            String authPassword,
            UpdateTrainerProfileRequest request
    ) {
        Trainer trainer = authService.authenticateTrainer(authUsername, authPassword);
        if (!trainer.getUser().getUsername().equals(request.username())) {
            throw new ValidationException("Username cannot be changed or does not match authenticated user");
        }
        validateName(request.firstName(), "First name");
        validateName(request.lastName(), "Last name");
        if (request.isActive() == null) {
            throw new ValidationException("isActive is required");
        }

        // Note 9.a.IV: Specialization is read-only on trainer profile update
        User user = trainer.getUser();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setIsActive(request.isActive());

        Trainer updated = trainerDao.update(trainer);
        log.info("Updated Trainer profile: {}", authUsername);
        return dtoMapper.toUpdateTrainerProfile(updated);
    }

    @Transactional
    public void activateOrDeactivate(String authUsername, String authPassword, String targetUsername, boolean active) {
        Trainer trainer = authService.authenticateTrainer(authUsername, authPassword);
        if (!trainer.getUser().getUsername().equals(targetUsername)) {
            throw new ValidationException("Access denied to modify another trainer status");
        }
        Boolean current = trainer.getUser().getIsActive();
        if (Objects.equals(current, active)) {
            throw new ValidationException("Trainer is already in state isActive=" + active);
        }
        trainer.getUser().setIsActive(active);
        trainerDao.update(trainer);
        log.info("Changed trainer {} isActive status to {}", authUsername, active);
    }

    @Transactional(readOnly = true)
    public List<TrainerSummaryResponse> getNotAssignedToTrainee(
            String authUsername,
            String authPassword,
            String targetTraineeUsername
    ) {
        Trainee trainee = authService.authenticateTrainee(authUsername, authPassword);
        if (!trainee.getUser().getUsername().equals(targetTraineeUsername)) {
            throw new ValidationException("Access denied to view unassigned trainers for another trainee");
        }
        return trainerDao.findNotAssignedToTrainee(targetTraineeUsername).stream()
                .map(dtoMapper::toTrainerSummary)
                .toList();
    }

    private void validateName(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(fieldName + " is required");
        }
    }
}
