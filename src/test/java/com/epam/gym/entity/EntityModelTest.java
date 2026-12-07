package com.epam.gym.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class EntityModelTest {

    @Test
    void shouldVerifyEntityGettersAndSetters() {
        TrainingType type = new TrainingType(1L, "Yoga");
        assertEquals(1L, type.getId());
        assertEquals("Yoga", type.getTrainingTypeName());

        User user = new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass", true);
        user.setId(10L);
        assertEquals(10L, user.getId());
        assertEquals("Oleh.Liashyk", user.getUsername());
        assertEquals("Oleh", user.getFirstName());
        assertEquals("Liashyk", user.getLastName());
        assertEquals("pass", user.getPassword());
        assertTrue(user.getIsActive());

        Trainer trainer = new Trainer();
        trainer.setId(20L);
        trainer.setUser(user);
        trainer.setSpecialization(type);
        trainer.setTrainees(new HashSet<>());
        assertEquals(20L, trainer.getId());
        assertEquals(user, trainer.getUser());
        assertEquals(type, trainer.getSpecialization());
        assertNotNull(trainer.getTrainees());

        Trainee trainee = new Trainee();
        trainee.setId(30L);
        trainee.setUser(user);
        trainee.setDateOfBirth(LocalDate.of(1992, 1, 1));
        trainee.setAddress("Varash");
        trainee.setTrainers(new HashSet<>());
        assertEquals(30L, trainee.getId());
        assertEquals(user, trainee.getUser());
        assertEquals(LocalDate.of(1992, 1, 1), trainee.getDateOfBirth());
        assertEquals("Varash", trainee.getAddress());
        assertNotNull(trainee.getTrainers());

        Training training = new Training();
        training.setId(40L);
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName("Morning Yoga");
        training.setTrainingType(type);
        training.setTrainingDate(LocalDate.now());
        training.setTrainingDuration(60);
        assertEquals(40L, training.getId());
        assertEquals(trainee, training.getTrainee());
        assertEquals(trainer, training.getTrainer());
        assertEquals("Morning Yoga", training.getTrainingName());
        assertEquals(type, training.getTrainingType());
        assertNotNull(training.getTrainingDate());
        assertEquals(60, training.getTrainingDuration());
    }
}