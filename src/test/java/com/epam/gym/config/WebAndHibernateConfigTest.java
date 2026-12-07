package com.epam.gym.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class WebAndHibernateConfigTest {

    @Test
    void shouldConfigureWebMvcAndWebAppInitializer() throws Exception {
        WebMvcConfig webMvcConfig = new WebMvcConfig();
        ObjectMapper mapper = webMvcConfig.objectMapper();
        assertNotNull(mapper);
        assertFalse(mapper.isEnabled(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        String jsonDate = mapper.writeValueAsString(LocalDate.of(2026, 12, 7));
        assertEquals("\"2026-12-07\"", jsonDate);

        List<HttpMessageConverter<?>> converters = new ArrayList<>();
        webMvcConfig.configureMessageConverters(converters);
        assertEquals(1, converters.size());
        assertInstanceOf(MappingJackson2HttpMessageConverter.class, converters.get(0));

        assertNotNull(webMvcConfig.validator());
        assertNotNull(webMvcConfig.getValidator());

        WebAppInitializer initializer = new WebAppInitializer();
        assertArrayEquals(new Class<?>[]{HibernateConfig.class}, initializer.getRootConfigClasses());
        assertArrayEquals(new Class<?>[]{WebMvcConfig.class}, initializer.getServletConfigClasses());
        assertArrayEquals(new String[]{"/"}, initializer.getServletMappings());
        assertEquals(1, initializer.getServletFilters().length);
    }

    @Test
    void shouldCreateSessionFactoryAndTransactionManagerBeans() {
        HibernateConfig hibernateConfig = new HibernateConfig();
        ReflectionTestUtils.setField(hibernateConfig, "hbm2ddlAuto", "update");
        ReflectionTestUtils.setField(hibernateConfig, "showSql", "false");
        ReflectionTestUtils.setField(hibernateConfig, "formatSql", "false");

        DataSource mockDataSource = mock(DataSource.class);
        LocalSessionFactoryBean factoryBean = hibernateConfig.sessionFactory(mockDataSource);
        assertNotNull(factoryBean);

        SessionFactory mockSessionFactory = mock(SessionFactory.class);
        PlatformTransactionManager txManager = hibernateConfig.transactionManager(mockSessionFactory);
        assertNotNull(txManager);
    }
}