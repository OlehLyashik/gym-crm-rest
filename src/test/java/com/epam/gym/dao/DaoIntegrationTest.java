package com.epam.gym.dao;

import com.epam.gym.config.HibernateConfig;
import com.epam.gym.entity.*;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "run.db.tests", matches = "true")
class DaoIntegrationTest {

    private static AnnotationConfigApplicationContext context;
    private static SessionFactory sessionFactory;
    private static TransactionTemplate transactionTemplate;
    private static TraineeDao traineeDao;
    private static TrainerDao trainerDao;
    private static TrainingDao trainingDao;
    private static TrainingTypeDao trainingTypeDao;
    private static UserDao userDao;

    @BeforeAll
    static void setUpContext() {
        context = new AnnotationConfigApplicationContext(HibernateConfig.class);
        sessionFactory = context.getBean(SessionFactory.class);
        transactionTemplate = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        traineeDao = context.getBean(TraineeDao.class);
        trainerDao = context.getBean(TrainerDao.class);
        trainingDao = context.getBean(TrainingDao.class);
        trainingTypeDao = context.getBean(TrainingTypeDao.class);
        userDao = context.getBean(UserDao.class);
    }

    @AfterAll
    static void tearDownContext() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void shouldVerifySeededTrainingTypesAndUserQueries() {
        transactionTemplate.executeWithoutResult(status -> {
            status.setRollbackOnly();
            List<TrainingType> all = trainingTypeDao.findAll();
            assertFalse(all.isEmpty());

            String suffix = UUID.randomUUID().toString().substring(0, 6);
            String trainerUsername = "Test.Trainer." + suffix;
            String traineeUsername = "Test.Trainee." + suffix;

            TrainingType fitness = trainingTypeDao.findByName("Fitness").orElseThrow();

            Trainer trainer = new Trainer();
            trainer.setUser(new User("Test", "Trainer", trainerUsername, "pass123456", true));
            trainer.setSpecialization(fitness);
            trainerDao.save(trainer);

            Trainee trainee = new Trainee();
            trainee.setUser(new User("Test", "Trainee", traineeUsername, "pass123456", true));
            trainee.setDateOfBirth(LocalDate.of(1992, 1, 1));
            trainee.setAddress("Varash");
            trainee.getTrainers().add(trainer);
            traineeDao.save(trainee);

            Training training = new Training();
            training.setTrainee(trainee);
            training.setTrainer(trainer);
            training.setTrainingName("Integration Session");
            training.setTrainingType(fitness);
            training.setTrainingDate(LocalDate.now());
            training.setTrainingDuration(45);
            trainingDao.save(training);

            sessionFactory.getCurrentSession().flush();

            assertTrue(userDao.existsByUsername(trainerUsername));
            assertEquals(1, trainerDao.findByUsernames(Set.of(trainerUsername)).size());
        });
    }
}
