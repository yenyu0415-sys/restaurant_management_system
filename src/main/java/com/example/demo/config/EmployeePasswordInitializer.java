
package com.example.demo.config;

import com.example.demo.entity.Employee;
import com.example.demo.repository.EmployeeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
public class EmployeePasswordInitializer implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.employee.initial-password:}")
    private String initialPassword;

    public EmployeePasswordInitializer(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (initialPassword == null || initialPassword.isBlank()) {
            return;
        }

        if (initialPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Initial password must be at least 8 characters.");
        }

        Employee employee = employeeRepository.findById(1L)
                .orElseThrow(() ->
                        new IllegalStateException("Employee ID 1 not found."));

        String currentPassword = employee.getPassword();

        // Do not overwrite an existing BCrypt password.
        if (currentPassword != null
                && currentPassword.startsWith("$2")) {
            System.out.println(
                    "Employee password is already initialized.");
            return;
        }

        employee.setPassword(passwordEncoder.encode(initialPassword));

        employeeRepository.save(employee);

        System.out.println(
                "Initial employee password has been securely updated.");
    }
}
