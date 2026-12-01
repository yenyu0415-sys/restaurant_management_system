
package com.example.demo.controller;

import com.example.demo.dto.ChangePasswordRequest;
import com.example.demo.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/me")
    public Map<String, Long> getCurrentEmployeeId(
            Authentication authentication) {

        return Map.of(
                "employeeId",
                Long.parseLong(authentication.getName())
        );
    }

    @PatchMapping("/me/password")
    public ResponseEntity<String> changePassword(
            @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        Long employeeId = Long.parseLong(authentication.getName());

        employeeService.changePassword(
                employeeId,
                request.getCurrentPassword(),
                request.getNewPassword()
        );

        return ResponseEntity.ok("Password changed successfully");
    }
}
