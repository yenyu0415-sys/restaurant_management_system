
package com.example.demo.controller;

import com.example.demo.entity.DiningSession;
import com.example.demo.service.DiningSessionService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/dining-sessions")
public class DiningSessionController {

    private final DiningSessionService diningSessionService;

    public DiningSessionController(
            DiningSessionService diningSessionService) {
        this.diningSessionService = diningSessionService;
    }

    // Get all dining sessions
    @GetMapping
    public List<DiningSession> getAllSessions() {
        return diningSessionService.getAllSessions();
    }

    // Get dining session by ID
    @GetMapping("/{id}")
    public DiningSession getSessionById(@PathVariable Long id) {
        return diningSessionService.getSessionById(id);
    }

    // Get active session by table ID
    @GetMapping("/active/table/{tableId}")
    public DiningSession getActiveSessionByTableId(
            @PathVariable Long tableId) {

        return diningSessionService
                .getActiveSessionByTableId(tableId);
    }

    // Start dining session with guest count
    @PostMapping("/start/{tableId}")
    public DiningSession startSession(
            @PathVariable Long tableId,
            @RequestParam(defaultValue = "1") Integer guestCount) {

        return diningSessionService.startSession(
                tableId,
                guestCount
        );
    }

    // End dining session
    @PatchMapping("/{id}/end")
    public DiningSession endSession(@PathVariable Long id) {
        return diningSessionService.endSession(id);
    }
}
