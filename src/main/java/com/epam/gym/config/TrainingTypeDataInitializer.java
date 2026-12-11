package com.epam.gym.config;

import com.epam.gym.entity.TrainingType;
import jakarta.annotation.PostConstruct;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class TrainingTypeDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(TrainingTypeDataInitializer.class);

    private static final List<String> DEFAULT_TYPES = List.of(
            "Fitness", "Yoga", "Zumba", "Stretching", "Resistance"
    );

    private final SessionFactory sessionFactory;

    public TrainingTypeDataInitializer(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @PostConstruct
    public void seedTrainingTypes() {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            for (String typeName : DEFAULT_TYPES) {
                Long count = session.createQuery(
                                "SELECT COUNT(t.id) FROM TrainingType t WHERE t.trainingTypeName = :name",
                                Long.class)
                        .setParameter("name", typeName)
                        .uniqueResult();
                if (count == null || count == 0L) {
                    session.persist(new TrainingType(null, typeName));
                }
            }
            tx.commit();
            log.info("Training types verified/seeded ({} default entries)", DEFAULT_TYPES.size());
        } catch (Exception ex) {
            if (tx != null && tx.getStatus().canRollback()) {
                tx.rollback();
            }
            throw ex;
        }
    }
}
