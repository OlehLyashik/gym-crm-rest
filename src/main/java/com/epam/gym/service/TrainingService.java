package com.epam.gym.service;

import com.epam.gym.dao.TraineeDao;
import com.epam.gym.dao.TrainerDao;
import com.epam.gym.dao.TrainingDao;
import com.epam.gym.dao.TrainingTypeDao;
import com.epam.gym.dto.request.AddTrainingRequest;
import com.epam.gym.dto.response.TraineeTrainingResponse;
import com.epam.gym.dto.response.TrainerTrainingResponse;
import com.epam.gym.dto.response.TrainingTypeResponse;
import com.epam.gym.entity.Trainee;
import com.epam.gym.entity.Trainer;
import com.epam.gym.entity.Training;
import com.epam.gym.exception.EntityNotFoundException;
import com.epam.gym.exception.ValidationException;
import com.epam.gym.util.DtoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final TrainingTypeDao trainingTypeDao;
    private final AuthService authService;
    private final DtoMapper dtoMapper;

    public TrainingService(
            TrainingDao trainingDao,
            TraineeDao traineeDao,
            TrainerDao trainerDao,
            TrainingTypeDao trainingTypeDao,
            AuthService authService,
            DtoMapper dtoMapper
    ) {
        this.trainingDao = trainingDao;
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.trainingTypeDao = trainingTypeDao;
        this.authService = authService;
        this.dtoMapper = dtoMapper;
    }

    @Transactional
    public void addTraining(
            String authUsername,
            String authPassword,
            AddTrainingRequest request
    ) {
        authService.authenticateAnyParticipant(authUsername, authPassword);

        if (request.traineeUsername() == null || request.traineeUsername().isBlank()
                || request.trainerUsername() == null || request.trainerUsername().isBlank()
                || request.trainingName() == null || request.trainingName().isBlank()
                || request.trainingDate() == null
                || request.trainingDuration() == null || request.trainingDuration() <= 0) {
            throw new ValidationException("All training fields are required and duration must be positive");
        }

        boolean isParticipant = authUsername.equals(request.traineeUsername())
                || authUsername.equals(request.trainerUsername());
        if (!isParticipant) {
            throw new ValidationException("Authenticated user must be either the trainee or the trainer of the training");
        }

        Trainee trainee = traineeDao.findByUsername(request.traineeUsername())
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + request.traineeUsername()));
        Trainer trainer = trainerDao.findByUsername(request.trainerUsername())
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + request.trainerUsername()));

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(request.trainingName().trim());
        training.setTrainingType(trainer.getSpecialization());
        training.setTrainingDate(request.trainingDate());
        training.setTrainingDuration(request.trainingDuration());

        trainee.getTrainers().add(trainer);

        trainingDao.save(training);
        log.info("Added Training '{}' between trainee {} and trainer {}",
                request.trainingName(), request.traineeUsername(), request.trainerUsername());
    }

    @Transactional(readOnly = true)
    public List<TraineeTrainingResponse> getTraineeTrainings(
            String authUsername,
            String authPassword,
            String targetTraineeUsername,
            LocalDate fromDate,
            LocalDate toDate,
            String trainerName,
            String trainingTypeName
    ) {
        Trainee authenticated = authService.authenticateTrainee(authUsername, authPassword);
        if (!authenticated.getUser().getUsername().equals(targetTraineeUsername)) {
            throw new ValidationException("Access denied to another trainee's trainings");
        }
        return trainingDao.findTraineeTrainingsByCriteria(
                        targetTraineeUsername, fromDate, toDate, trainerName, trainingTypeName
                ).stream()
                .map(dtoMapper::toTraineeTraining)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrainerTrainingResponse> getTrainerTrainings(
            String authUsername,
            String authPassword,
            String targetTrainerUsername,
            LocalDate fromDate,
            LocalDate toDate,
            String traineeName
    ) {
        Trainer authenticated = authService.authenticateTrainer(authUsername, authPassword);
        if (!authenticated.getUser().getUsername().equals(targetTrainerUsername)) {
            throw new ValidationException("Access denied to another trainer's trainings");
        }
        return trainingDao.findTrainerTrainingsByCriteria(
                        targetTrainerUsername, fromDate, toDate, traineeName
                ).stream()
                .map(dtoMapper::toTrainerTraining)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrainingTypeResponse> getAllTrainingTypes() {
        return trainingTypeDao.findAll().stream()
                .map(dtoMapper::toTrainingType)
                .toList();
    }
}
