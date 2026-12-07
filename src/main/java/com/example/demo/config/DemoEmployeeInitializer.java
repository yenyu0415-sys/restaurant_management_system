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
@Profile("demo")
public class DemoEmployeeInitializer implements CommandLineRunner {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.employee.demo-password:}")
    private String demoPassword;

    @Value("${app.employee.demo-name:Demo Staff}")
    private String demoName;

    @Value("${app.employee.demo-username:demo.staff}")
    private String demoUsername;

    public DemoEmployeeInitializer(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (demoPassword == null || demoPassword.isBlank()) {
            throw new IllegalStateException(
                    "Demo employee password is not configured.");
        }

        if (demoPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "Demo employee password must be at least 8 characters.");
        }

        // Do not create duplicate demo employees.
        if (employeeRepository.existsByUsername(demoUsername)) {
            System.out.println(
                    "Demo employee already exists. No changes made.");
            return;
        }

        Employee employee = new Employee();
        employee.setEmployeeName(demoName);
        employee.setUsername(demoUsername);
        employee.setPassword(passwordEncoder.encode(demoPassword));
        employee.setRole("STAFF");
        employee.setActive(true);

        employeeRepository.save(employee);

        System.out.println(
                "Demo employee account has been created.");
    }
}
