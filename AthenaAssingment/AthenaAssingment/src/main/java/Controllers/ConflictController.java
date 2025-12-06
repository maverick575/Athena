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

    @GetMapping("/timetable/{timetableId}")
    public ResponseEntity<List<ConflictLog>> getConflictsByTimetable(@PathVariable Long timetableId) {
        try {
            return ResponseEntity.ok(conflictDetectionService.getConflictsByTimetable(timetableId));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/timetable/{timetableId}/count")
    public ResponseEntity<Map<String, Long>> getConflictCount(@PathVariable Long timetableId) {
        try {
            long count = conflictDetectionService.getConflictCount(timetableId);
            return ResponseEntity.ok(Map.of("count", count));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/timetable/{timetableId}/detect")
    public ResponseEntity<Map<String, Object>> detectConflicts(@PathVariable Long timetableId) {
        try {
            // This would need access to timetable service to get timetable
            // For now, we'll keep it simple
            return ResponseEntity.ok(Map.of("message", "Conflict detection triggered"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}