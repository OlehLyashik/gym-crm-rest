package com.epam.gym.config;

import com.epam.gym.entity.TrainingType;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.query.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingTypeDataInitializerTest {

    @Mock
    private SessionFactory sessionFactory;

    @Mock
    private Session session;

    @Mock
    private Transaction transaction;

    @Mock
    private Query<Long> query;

    private TrainingTypeDataInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new TrainingTypeDataInitializer(sessionFactory);
        when(sessionFactory.openSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);
        when(session.createQuery(anyString(), eq(Long.class))).thenReturn(query);
        when(query.setParameter(eq("name"), anyString())).thenReturn(query);
    }

    @Test
    void shouldSeedAllDefaultTypesWhenDatabaseIsEmpty() {
        when(query.uniqueResult()).thenReturn(0L);
        initializer.seedTrainingTypes();
        verify(session, times(5)).persist(any(TrainingType.class));
        verify(transaction).commit();
    }

    @Test
    void shouldSkipSeedingWhenTypesAlreadyExist() {
        when(query.uniqueResult()).thenReturn(1L);
        initializer.seedTrainingTypes();
        verify(session, never()).persist(any(TrainingType.class));
        verify(transaction).commit();
    }

    @Test
    void shouldRollbackAndRethrowWhenQueryFails() {
        when(query.uniqueResult()).thenThrow(new RuntimeException("DB error"));
        when(transaction.getStatus()).thenReturn(org.hibernate.resource.transaction.spi.TransactionStatus.ACTIVE);
        assertThrows(RuntimeException.class, () -> initializer.seedTrainingTypes());
        verify(transaction).rollback();
    }

    @Test
    void shouldSeedWhenCountIsNullAndSkipRollbackWhenCannotRollback() {
        when(query.uniqueResult()).thenReturn(null);
        initializer.seedTrainingTypes();
        verify(session, times(5)).persist(any(TrainingType.class));

        when(query.uniqueResult()).thenThrow(new RuntimeException("DB fail"));
        when(transaction.getStatus()).thenReturn(org.hibernate.resource.transaction.spi.TransactionStatus.COMMITTED);
        assertThrows(RuntimeException.class, () -> initializer.seedTrainingTypes());
        verify(transaction, never()).rollback();
    }
}
