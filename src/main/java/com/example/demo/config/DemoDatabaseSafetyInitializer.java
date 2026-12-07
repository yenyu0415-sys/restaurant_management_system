package com.example.demo.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

public final class DemoDatabaseSafetyInitializer
        implements EnvironmentPostProcessor {

    private static final String EXPECTED_URL =
            "jdbc:mysql://localhost:3306/restaurant_management_system_demo";

    private static final String MYSQL_DRIVER =
            "com.mysql.cj.jdbc.Driver";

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
    public void postProcessEnvironment(
            ConfigurableEnvironment environment,
            SpringApplication application) {

        Set<String> activeProfiles =
                Set.of(environment.getActiveProfiles());

        // Demo가 아닌 실행에는 영향을 주지 않는다.
        if (!activeProfiles.contains("demo")) {
            return;
        }

        validate(environment);
    }

    private static void validate(ConfigurableEnvironment environment) {

        String configuredUrl =
                environment.getProperty("spring.datasource.url");

        if (!EXPECTED_URL.equals(configuredUrl)) {
            throw unsafeConfiguration("spring.datasource.url");
        }

        for (String property : URL_PROPERTIES) {
            String value = environment.getProperty(property);

            if (StringUtils.hasText(value)
                    && !EXPECTED_URL.equals(value)) {
                throw unsafeConfiguration(property);
            }
        }

        String configuredDriver =
                environment.getProperty(
                        "spring.datasource.driver-class-name");

        if (!MYSQL_DRIVER.equals(configuredDriver)) {
            throw unsafeConfiguration(
                    "spring.datasource.driver-class-name");
        }

        for (String property : DRIVER_PROPERTIES) {
            String value = environment.getProperty(property);

            if (StringUtils.hasText(value)
                    && !MYSQL_DRIVER.equals(value)) {
                throw unsafeConfiguration(property);
            }
        }

        rejectAlternativeDataSource(
                environment, "spring.datasource.jndi-name");

        rejectAlternativeDataSource(
                environment,
                "spring.datasource.hikari.data-source-class-name");

        String dataSourceType =
                environment.getProperty("spring.datasource.type");

        if (StringUtils.hasText(dataSourceType)
                && !"com.zaxxer.hikari.HikariDataSource"
                .equals(dataSourceType)) {
            throw unsafeConfiguration("spring.datasource.type");
        }

        if (!StringUtils.hasText(
                environment.getProperty("spring.datasource.username"))) {
            throw unsafeConfiguration("spring.datasource.username");
        }

        if (!StringUtils.hasText(
                environment.getProperty("spring.datasource.password"))) {
            throw unsafeConfiguration("spring.datasource.password");
        }
    }

    private static void rejectAlternativeDataSource(
            ConfigurableEnvironment environment,
            String property) {

        if (StringUtils.hasText(environment.getProperty(property))) {
            throw unsafeConfiguration(property);
        }
    }

    private static IllegalStateException unsafeConfiguration(
            String property) {

        return new IllegalStateException(
                "Unsafe demo datasource configuration at property: "
                        + property);
    }
}
