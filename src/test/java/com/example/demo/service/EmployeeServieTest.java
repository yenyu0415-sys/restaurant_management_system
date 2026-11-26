
package com.example.demo.service;

import com.example.demo.entity.Employee;
import com.example.demo.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeService employeeService;

    @Test
    void changePasswordSuccessfully() {

        Employee employee = new Employee();
        employee.setEmployeeId(1L);
        employee.setPassword("old-hashed-password");

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        when(passwordEncoder.matches(
                "oldPassword123", "old-hashed-password"))
                .thenReturn(true);

        when(passwordEncoder.encode("newPassword123"))
                .thenReturn("new-hashed-password");

        employeeService.changePassword(
                1L, "oldPassword123", "newPassword123");

        assertEquals(
                "new-hashed-password",
                employee.getPassword());

        verify(employeeRepository).save(employee);
    }

    @Test
    void changePasswordFailsWhenEmployeeNotFound() {

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.changePassword(
                        1L, "oldPassword123", "newPassword123"));

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void changePasswordFailsWhenCurrentPasswordIsIncorrect() {

        Employee employee = new Employee();
        employee.setPassword("old-hashed-password");

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        when(passwordEncoder.matches(
                "wrongPassword", "old-hashed-password"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.changePassword(
                        1L, "wrongPassword", "newPassword123"));

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void changePasswordFailsWhenNewPasswordIsTooShort() {

        Employee employee = new Employee();
        employee.setPassword("old-hashed-password");

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        when(passwordEncoder.matches(
                "oldPassword123", "old-hashed-password"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.changePassword(
                        1L, "oldPassword123", "123"));

        verify(employeeRepository, never()).save(any());
    }
}
