package com.example.demo.config;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;

import java.util.Arrays;
import java.util.List;

/** Fails before the test context creates a datasource unless it is isolated H2. */
public final class TestDatabaseSafetyInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    public static final String EXPECTED_H2_URL =
            "jdbc:h2:mem:restaurant_management_system_test;MODE=MySQL;"
                    + "DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
    private static final String H2_DRIVER = "org.h2.Driver";

    private static final List<String> URL_PROPERTIES = List.of(
            "spring.datasource.url",
            "spring.datasource.hikari.jdbc-url",
            "spring.jpa.properties.hibernate.connection.url",
            "jakarta.persistence.jdbc.url",
            "hibernate.connection.url"
    );

    private static final List<String> DRIVER_PROPERTIES = List.of(
            "spring.datasource.driver-class-name",
            "spring.datasource.hikari.driver-class-name",
            "spring.jpa.properties.hibernate.connection.driver_class",
            "jakarta.persistence.jdbc.driver",
            "hibernate.connection.driver_class"
    );

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        Environment environment = applicationContext.getEnvironment();
        applicationContext.addBeanFactoryPostProcessor(
                beanFactory -> validateIfDataSourceIsConfigured(
                        beanFactory, environment));
    }

    private static void validateIfDataSourceIsConfigured(
            ConfigurableListableBeanFactory beanFactory, Environment environment) {
        // MVC slices do not create a datasource; database-backed contexts do.
        // BeanFactoryPostProcessors run before datasource beans are instantiated.
        if (beanFactory.getBeanNamesForType(DataSource.class, true, false).length > 0) {
            validate(environment);
        }
    }

    public static void validate(Environment environment) {
        if (!Arrays.asList(environment.getActiveProfiles()).contains("test")) {
            throw new IllegalStateException(
                    "Spring integration tests must activate the test profile");
        }

        String configuredUrl = environment.getProperty("spring.datasource.url");
        if (!EXPECTED_H2_URL.equals(configuredUrl)) {
            throw unsafeConfiguration("spring.datasource.url");
        }

        for (String property : URL_PROPERTIES) {
            String value = environment.getProperty(property);
            if (StringUtils.hasText(value) && !EXPECTED_H2_URL.equals(value)) {
                throw unsafeConfiguration(property);
            }
        }

        String configuredDriver =
                environment.getProperty("spring.datasource.driver-class-name");
        if (!H2_DRIVER.equals(configuredDriver)) {
            throw unsafeConfiguration("spring.datasource.driver-class-name");
        }

        for (String property : DRIVER_PROPERTIES) {
            String value = environment.getProperty(property);
            if (StringUtils.hasText(value) && !H2_DRIVER.equals(value)) {
                throw unsafeConfiguration(property);
            }
        }

        rejectAlternativeDataSource(environment, "spring.datasource.jndi-name");
        rejectAlternativeDataSource(
                environment, "spring.datasource.hikari.data-source-class-name");

        String dataSourceType = environment.getProperty("spring.datasource.type");
        if (StringUtils.hasText(dataSourceType)
                && !"com.zaxxer.hikari.HikariDataSource".equals(dataSourceType)) {
            throw unsafeConfiguration("spring.datasource.type");
        }
    }

    private static void rejectAlternativeDataSource(
            Environment environment, String property) {
        if (StringUtils.hasText(environment.getProperty(property))) {
            throw unsafeConfiguration(property);
        }
    }

    private static IllegalStateException unsafeConfiguration(String property) {
        // Do not include configured values: they may contain credentials.
        return new IllegalStateException(
                "Unsafe test datasource configuration at property: " + property);
    }
}
