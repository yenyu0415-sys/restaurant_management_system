
package com.example.demo.service;

import com.example.demo.entity.Employee;
import com.example.demo.repository.EmployeeRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class EmployeeUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;

    public EmployeeUserDetailsService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String employeeId)
            throws UsernameNotFoundException {

        Long id;

        try {
            id = Long.parseLong(employeeId);
        } catch (NumberFormatException e) {
            throw new UsernameNotFoundException("Invalid employee ID");
        }

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Employee not found"));

        if (!employee.isActive()) {
            throw new UsernameNotFoundException("Employee account is inactive");
        }

        return User.withUsername(employee.getEmployeeId().toString())
                .password(employee.getPassword())
                .roles(employee.getRole())
                .disabled(!employee.isActive())
                .build();
    }
}

