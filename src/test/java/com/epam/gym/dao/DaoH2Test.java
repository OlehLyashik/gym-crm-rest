package com.epam.gym.dao;

import com.epam.gym.dao.impl.*;
import com.epam.gym.entity.*;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DaoH2Test {

    private static SessionFactory sessionFactory;
    private static TraineeDaoImpl traineeDao;
    private static TrainerDaoImpl trainerDao;
    private static TrainingDaoImpl trainingDao;
    private static TrainingTypeDaoImpl trainingTypeDao;
    private static UserDaoImpl userDao;

    @BeforeAll
    static void setUp() {
        Configuration cfg = new Configuration();
        cfg.setProperty("hibernate.connection.driver_class", "org.h2.Driver");
        cfg.setProperty("hibernate.connection.url", "jdbc:h2:mem:gymdb;DB_CLOSE_DELAY=-1;MODE=MySQL");
        cfg.setProperty("hibernate.connection.username", "sa");
        cfg.setProperty("hibernate.connection.password", "");
        cfg.setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
        cfg.setProperty("hibernate.hbm2ddl.auto", "create-drop");
        cfg.setProperty("hibernate.current_session_context_class", "thread");

        cfg.addAnnotatedClass(User.class);
        cfg.addAnnotatedClass(Trainee.class);
        cfg.addAnnotatedClass(Trainer.class);
        cfg.addAnnotatedClass(Training.class);
        cfg.addAnnotatedClass(TrainingType.class);

        sessionFactory = cfg.buildSessionFactory();
        traineeDao = new TraineeDaoImpl(sessionFactory);
        trainerDao = new TrainerDaoImpl(sessionFactory);
        trainingDao = new TrainingDaoImpl(sessionFactory);
        trainingTypeDao = new TrainingTypeDaoImpl(sessionFactory);
        userDao = new UserDaoImpl(sessionFactory);
    }

    @AfterAll
    static void tearDown() {
        if (sessionFactory != null) {
            sessionFactory.close();
        }
    }

    @Test
    void shouldRunCoreDaoOperationsInH2() {
        var tx = sessionFactory.getCurrentSession().beginTransaction();
        try {
            TrainingType fitness = new TrainingType(null, "Fitness");
            sessionFactory.getCurrentSession().persist(fitness);

            Trainer trainer = new Trainer();
            trainer.setUser(new User("John", "Doe", "John.Doe", "pass", true));
            trainer.setSpecialization(fitness);
            trainerDao.save(trainer);

            Trainee trainee = new Trainee();
            trainee.setUser(new User("Oleh", "Liashyk", "Oleh.Liashyk", "pass", true));
            trainee.setDateOfBirth(LocalDate.of(1992, 1, 1));
            trainee.setAddress("Varash");
            trainee.getTrainers().add(trainer);
            traineeDao.save(trainee);

            Training training = new Training();
            training.setTrainee(trainee);
            training.setTrainer(trainer);
            training.setTrainingName("Morning Session");
            training.setTrainingType(fitness);
            training.setTrainingDate(LocalDate.of(2026, 12, 7));
            training.setTrainingDuration(60);
            trainingDao.save(training);

            sessionFactory.getCurrentSession().flush();

            assertTrue(userDao.existsByUsername("Oleh.Liashyk"));
            assertTrue(userDao.findByUsername("John.Doe").isPresent());
            assertTrue(traineeDao.existsByFirstNameAndLastName("oleh", "liashyk"));
            assertFalse(traineeDao.existsByFirstNameAndLastName("john", "doe"));
            assertTrue(trainerDao.existsByFirstNameAndLastName("JOHN", "DOE"));
            assertFalse(trainerDao.existsByFirstNameAndLastName("oleh", "liashyk"));
            assertTrue(trainingTypeDao.findByName("Fitness").isPresent());
            assertFalse(trainingTypeDao.findAll().isEmpty());
            assertTrue(traineeDao.findByUsername("Oleh.Liashyk").isPresent());
            assertTrue(trainerDao.findByUsername("John.Doe").isPresent());
            assertEquals(1, trainerDao.findByUsernames(Set.of("John.Doe")).size());
            assertFalse(trainingDao.findTraineeTrainingsByCriteria(
                    "Oleh.Liashyk", null, null, null, null
            ).isEmpty());
            assertFalse(trainingDao.findTrainerTrainingsByCriteria(
                    "John.Doe", null, null, null
            ).isEmpty());

            tx.rollback();
        } catch (Exception e) {
            if (tx.getStatus().canRollback()) {
                tx.rollback();
            }
            throw e;
        }
    }
}