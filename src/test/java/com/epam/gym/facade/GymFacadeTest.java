package com.epam.gym.facade;

import com.epam.gym.dto.request.*;
import com.epam.gym.dto.response.CredentialsResponse;
import com.epam.gym.service.AuthService;
import com.epam.gym.service.TraineeService;
import com.epam.gym.service.TrainerService;
import com.epam.gym.service.TrainingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    @Mock
    private TraineeService traineeService;

    @Mock
    private TrainerService trainerService;

    @Mock
    private TrainingService trainingService;

    @Mock
    private AuthService authService;

    @InjectMocks
    private GymFacade gymFacade;

    @Test
    void shouldDelegateAllOperationsToServices() {
        TraineeRegistrationRequest teeReq = new TraineeRegistrationRequest("Oleh", "Liashyk", null, "Varash");
        TrainerRegistrationRequest trReq = new TrainerRegistrationRequest("John", "Doe", 1L);
        when(traineeService.createProfile(teeReq)).thenReturn(new CredentialsResponse("Oleh.Liashyk", "p1"));
        when(trainerService.createProfile(trReq)).thenReturn(new CredentialsResponse("John.Doe", "p2"));

        assertEquals("Oleh.Liashyk", gymFacade.registerTrainee(teeReq).username());
        assertEquals("John.Doe", gymFacade.registerTrainer(trReq).username());

        gymFacade.login("Oleh.Liashyk", "p1");
        verify(authService).login("Oleh.Liashyk", "p1");

        ChangePasswordRequest cpReq = new ChangePasswordRequest("Oleh.Liashyk", "p1", "new1");
        gymFacade.changePassword(cpReq);
        verify(authService).changePassword("Oleh.Liashyk", "p1", "new1");

        gymFacade.getTraineeProfile("Oleh.Liashyk", "p1", "Oleh.Liashyk");
        verify(traineeService).getByUsername("Oleh.Liashyk", "p1", "Oleh.Liashyk");

        UpdateTraineeProfileRequest uTee = new UpdateTraineeProfileRequest("Oleh.Liashyk", "O", "L", null, "Addr", true);
        gymFacade.updateTraineeProfile("Oleh.Liashyk", "p1", uTee);
        verify(traineeService).updateProfile("Oleh.Liashyk", "p1", uTee);

        gymFacade.deleteTraineeProfile("Oleh.Liashyk", "p1", "Oleh.Liashyk");
        verify(traineeService).deleteByUsername("Oleh.Liashyk", "p1", "Oleh.Liashyk");

        gymFacade.getTrainerProfile("John.Doe", "p2", "John.Doe");
        verify(trainerService).getByUsername("John.Doe", "p2", "John.Doe");

        UpdateTrainerProfileRequest uTr = new UpdateTrainerProfileRequest("John.Doe", "J", "D", 1L, true);
        gymFacade.updateTrainerProfile("John.Doe", "p2", uTr);
        verify(trainerService).updateProfile("John.Doe", "p2", uTr);

        gymFacade.getNotAssignedTrainers("Oleh.Liashyk", "p1", "Oleh.Liashyk");
        verify(trainerService).getNotAssignedToTrainee("Oleh.Liashyk", "p1", "Oleh.Liashyk");

        gymFacade.updateTraineeTrainers("Oleh.Liashyk", "p1", "Oleh.Liashyk", List.of("John.Doe"));
        verify(traineeService).updateTrainersList("Oleh.Liashyk", "p1", "Oleh.Liashyk", List.of("John.Doe"));

        gymFacade.getTraineeTrainings("Oleh.Liashyk", "p1", "Oleh.Liashyk", null, null, null, null);
        verify(trainingService).getTraineeTrainings("Oleh.Liashyk", "p1", "Oleh.Liashyk", null, null, null, null);

        gymFacade.getTrainerTrainings("John.Doe", "p2", "John.Doe", null, null, null);
        verify(trainingService).getTrainerTrainings("John.Doe", "p2", "John.Doe", null, null, null);

        AddTrainingRequest addTr = new AddTrainingRequest("Oleh.Liashyk", "John.Doe", "Run", LocalDate.now(), 45);
        gymFacade.addTraining("Oleh.Liashyk", "p1", addTr);
        verify(trainingService).addTraining("Oleh.Liashyk", "p1", addTr);

        gymFacade.setTraineeActiveStatus("Oleh.Liashyk", "p1", "Oleh.Liashyk", false);
        verify(traineeService).activateOrDeactivate("Oleh.Liashyk", "p1", "Oleh.Liashyk", false);

        gymFacade.setTrainerActiveStatus("John.Doe", "p2", "John.Doe", false);
        verify(trainerService).activateOrDeactivate("John.Doe", "p2", "John.Doe", false);

        gymFacade.getTrainingTypes("Oleh.Liashyk", "p1");
        verify(authService).authenticateAnyParticipant("Oleh.Liashyk", "p1");
        verify(trainingService).getAllTrainingTypes();
    }
}
