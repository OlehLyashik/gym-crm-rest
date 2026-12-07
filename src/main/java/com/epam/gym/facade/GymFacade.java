package com.epam.gym.facade;

import com.epam.gym.dto.request.*;
import com.epam.gym.dto.response.*;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final AuthService authService;

    public GymFacade(
            TraineeService traineeService,
            TrainerService trainerService,
            TrainingService trainingService,
            AuthService authService
    ) {
        this.traineeService = traineeService;
        this.trainerService = trainerService;
        this.trainingService = trainingService;
        this.authService = authService;
    }

    public CredentialsResponse registerTrainee(TraineeRegistrationRequest request) {
        return traineeService.createProfile(request);
    }

    public CredentialsResponse registerTrainer(TrainerRegistrationRequest request) {
        return trainerService.createProfile(request);
    }

    public void login(String username, String password) {
        authService.login(username, password);
    }

    public void changePassword(ChangePasswordRequest request) {
        authService.changePassword(request.username(), request.oldPassword(), request.newPassword());
    }

    public TraineeProfileResponse getTraineeProfile(String authUsername, String authPassword, String targetUsername) {
        return traineeService.getByUsername(authUsername, authPassword, targetUsername);
    }

    public UpdateTraineeProfileResponse updateTraineeProfile(
            String authUsername,
            String authPassword,
            UpdateTraineeProfileRequest request
    ) {
        return traineeService.updateProfile(authUsername, authPassword, request);
    }

    public void deleteTraineeProfile(String authUsername, String authPassword, String targetUsername) {
        traineeService.deleteByUsername(authUsername, authPassword, targetUsername);
    }

    public TrainerProfileResponse getTrainerProfile(String authUsername, String authPassword, String targetUsername) {
        return trainerService.getByUsername(authUsername, authPassword, targetUsername);
    }

    public UpdateTrainerProfileResponse updateTrainerProfile(
            String authUsername,
            String authPassword,
            UpdateTrainerProfileRequest request
    ) {
        return trainerService.updateProfile(authUsername, authPassword, request);
    }

    public List<TrainerSummaryResponse> getNotAssignedTrainers(
            String authUsername,
            String authPassword,
            String targetTraineeUsername
    ) {
        return trainerService.getNotAssignedToTrainee(authUsername, authPassword, targetTraineeUsername);
    }

    public List<TrainerSummaryResponse> updateTraineeTrainers(
            String authUsername,
            String authPassword,
            String targetUsername,
            List<String> trainerUsernames
    ) {
        return traineeService.updateTrainersList(authUsername, authPassword, targetUsername, trainerUsernames);
    }

    public List<TraineeTrainingResponse> getTraineeTrainings(
            String authUsername,
            String authPassword,
            String targetTraineeUsername,
            LocalDate fromDate,
            LocalDate toDate,
            String trainerName,
            String trainingTypeName
    ) {
        return trainingService.getTraineeTrainings(
                authUsername, authPassword, targetTraineeUsername, fromDate, toDate, trainerName, trainingTypeName
        );
    }

    public List<TrainerTrainingResponse> getTrainerTrainings(
            String authUsername,
            String authPassword,
            String targetTrainerUsername,
            LocalDate fromDate,
            LocalDate toDate,
            String traineeName
    ) {
        return trainingService.getTrainerTrainings(
                authUsername, authPassword, targetTrainerUsername, fromDate, toDate, traineeName
        );
    }

    public void addTraining(String authUsername, String authPassword, AddTrainingRequest request) {
        trainingService.addTraining(authUsername, authPassword, request);
    }

    public void setTraineeActiveStatus(String authUsername, String authPassword, String targetUsername, boolean active) {
        traineeService.activateOrDeactivate(authUsername, authPassword, targetUsername, active);
    }

    public void setTrainerActiveStatus(String authUsername, String authPassword, String targetUsername, boolean active) {
        trainerService.activateOrDeactivate(authUsername, authPassword, targetUsername, active);
    }

    public List<TrainingTypeResponse> getTrainingTypes(String authUsername, String authPassword) {
        authService.authenticateAnyParticipant(authUsername, authPassword);
        return trainingService.getAllTrainingTypes();
    }
}
