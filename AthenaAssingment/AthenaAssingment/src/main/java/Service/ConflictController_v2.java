package com.example.timetable.controller;

import com.example.timetable.entity.ConflictLog;
import com.example.timetable.service.ConflictDetectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conflicts")
@RequiredArgsConstructor
public class ConflictController {

    private final ConflictDetectionService conflictDetectionService;

    // GET all conflicts for a timetable
    @GetMapping("/timetable/{timetableId}")
    public ResponseEntity<List<ConflictLog>> getConflictsByTimetable(@PathVariable Long timetableId) {
        try {
            List<ConflictLog> conflicts = conflictDetectionService.getConflictsByTimetable(timetableId);
            return ResponseEntity.ok(conflicts);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // GET conflict count
    @GetMapping("/timetable/{timetableId}/count")
    public ResponseEntity<Map<String, Object>> getConflictCount(@PathVariable Long timetableId) {
        try {
            long count = conflictDetectionService.getConflictCount(timetableId);
            List<ConflictLog> conflicts = conflictDetectionService.getConflictsByTimetable(timetableId);
            return ResponseEntity.ok(Map.of(
                    "timetableId", timetableId,
                    "conflictCount", count,
                    "hasConflicts", count > 0,
                    "conflicts", conflicts
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // GET conflicts grouped by type
    @GetMapping("/timetable/{timetableId}/by-type")
    public ResponseEntity<Map<String, Object>> getConflictsByType(@PathVariable Long timetableId) {
        try {
            Map<String, List<ConflictLog>> groupedConflicts = conflictDetectionService.getConflictsByType(timetableId);
            return ResponseEntity.ok(Map.of(
                    "timetableId", timetableId,
                    "conflictsByType", groupedConflicts
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // GET conflicts for a specific session
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<Map<String, Object>> getConflictsForSession(@PathVariable Long sessionId) {
        try {
            // You would need to implement this in the service
            return ResponseEntity.ok(Map.of(
                    "sessionId", sessionId,
                    "message", "Session-specific conflicts"
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // POST to trigger conflict detection (for manual trigger)
    @PostMapping("/timetable/{timetableId}/detect")
    public ResponseEntity<Map<String, Object>> detectConflicts(@PathVariable Long timetableId) {
        try {
            long count = conflictDetectionService.getConflictCount(timetableId);
            List<ConflictLog> conflicts = conflictDetectionService.getConflictsByTimetable(timetableId);
            
            return ResponseEntity.ok(Map.of(
                    "message", "Conflict detection completed",
                    "timetableId", timetableId,
                    "conflictCount", count,
                    "conflicts", conflicts
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", e.getMessage()
            ));
        }
    }

    // GET summary of all conflicts
    @GetMapping("/timetable/{timetableId}/summary")
    public ResponseEntity<Map<String, Object>> getConflictSummary(@PathVariable Long timetableId) {
        try {
            long totalConflicts = conflictDetectionService.getConflictCount(timetableId);
            Map<String, List<ConflictLog>> byType = conflictDetectionService.getConflictsByType(timetableId);

            Map<String, Long> conflictCounts = new java.util.HashMap<>();
            byType.forEach((type, conflicts) -> conflictCounts.put(type, (long) conflicts.size()));

            return ResponseEntity.ok(Map.of(
                    "timetableId", timetableId,
                    "totalConflicts", totalConflicts,
                    "conflictsByType", conflictCounts,
                    "hasCriticalConflicts", totalConflicts > 0
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}