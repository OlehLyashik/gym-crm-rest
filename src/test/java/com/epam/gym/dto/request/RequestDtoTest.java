package com.epam.gym.dto.request;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RequestDtoTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void shouldVerifyAllRequestRecordsAndValidation() {
        ActivateUserRequest activateReq = new ActivateUserRequest("Oleh.Liashyk", true);
        assertEquals("Oleh.Liashyk", activateReq.username());
        assertTrue(activateReq.isActive());
        assertTrue(validator.validate(activateReq).isEmpty());

        Set<ConstraintViolation<ActivateUserRequest>> invalidActivate =
                validator.validate(new ActivateUserRequest("", null));
        assertFalse(invalidActivate.isEmpty());

        AddTrainingRequest addTrainingReq = new AddTrainingRequest(
                "Oleh.Liashyk", "John.Doe", "Cardio", LocalDate.of(2026, 12, 7), 45
        );
        assertEquals(45, addTrainingReq.trainingDuration());
        assertTrue(validator.validate(addTrainingReq).isEmpty());
        assertFalse(validator.validate(
                new AddTrainingRequest("", "", "", null, -5)
        ).isEmpty());

        ChangePasswordRequest changePassReq = new ChangePasswordRequest("Oleh.Liashyk", "oldPass", "newPass");
        assertEquals("newPass", changePassReq.newPassword());
        assertTrue(validator.validate(changePassReq).isEmpty());
        assertFalse(validator.validate(new ChangePasswordRequest("", "", "")).isEmpty());

        TraineeRegistrationRequest traineeReg = new TraineeRegistrationRequest(
                "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash"
        );
        assertEquals("Varash", traineeReg.address());
        assertTrue(validator.validate(traineeReg).isEmpty());
        assertFalse(validator.validate(new TraineeRegistrationRequest("", "", null, null)).isEmpty());

        TrainerRegistrationRequest trainerReg = new TrainerRegistrationRequest("John", "Doe", 1L);
        assertEquals(1L, trainerReg.specializationId());
        assertTrue(validator.validate(trainerReg).isEmpty());
        assertFalse(validator.validate(new TrainerRegistrationRequest("", "", null)).isEmpty());

        UpdateTraineeProfileRequest updateTrainee = new UpdateTraineeProfileRequest(
                "Oleh.Liashyk", "Oleh", "Liashyk", LocalDate.of(1992, 1, 1), "Varash", true
        );
        assertTrue(updateTrainee.isActive());
        assertTrue(validator.validate(updateTrainee).isEmpty());

        UpdateTraineeTrainersRequest updateTrainers = new UpdateTraineeTrainersRequest(
                "Oleh.Liashyk", List.of("John.Doe")
        );
        assertEquals(1, updateTrainers.trainerUsernames().size());
        assertTrue(validator.validate(updateTrainers).isEmpty());

        UpdateTrainerProfileRequest updateTrainer = new UpdateTrainerProfileRequest(
                "John.Doe", "John", "Doe", 1L, true
        );
        assertEquals("John.Doe", updateTrainer.username());
        assertTrue(validator.validate(updateTrainer).isEmpty());

        assertNotEquals(new ActivateUserRequest("Other", false), activateReq);
        assertNotNull(addTrainingReq.toString());
        assertTrue(changePassReq.hashCode() != 0);
    }
}