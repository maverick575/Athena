package com.example.timetable.controller;

import com.example.timetable.entity.Timetable;
import com.example.timetable.entity.Session;
import com.example.timetable.service.TimetableService;
import com.example.timetable.service.ConflictDetectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/timetables")
@RequiredArgsConstructor
public class TimetableController {

    private final TimetableService timetableService;
    private final ConflictDetectionService conflictDetectionService;

    @PostMapping
    public ResponseEntity<Timetable> createTimetable(@RequestParam Long institutionId, @RequestParam String name) {
        try {
            return ResponseEntity.ok(timetableService.createTimetable(institutionId, name));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Timetable> getTimetable(@PathVariable Long id) {
        return timetableService.getTimetableById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/institution/{institutionId}")
    public ResponseEntity<List<Timetable>> getTimetablesByInstitution(@PathVariable Long institutionId) {
        return ResponseEntity.ok(timetableService.getTimetablesByInstitution(institutionId));
    }

    @GetMapping("/institution/{institutionId}/active")
    public ResponseEntity<Timetable> getActiveTimetable(@PathVariable Long institutionId) {
        return timetableService.getActiveTimetable(institutionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/sessions")
    public ResponseEntity<List<Session>> getSessionsByTimetable(@PathVariable Long id) {
        return ResponseEntity.ok(timetableService.getSessionsByTimetable(id));
    }

    @PostMapping("/{id}/generate")
    public ResponseEntity<Timetable> generateTimetable(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(timetableService.generateTimetable(id));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(null);
        }
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<Timetable> activateTimetable(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(timetableService.activateTimetable(id));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTimetable(@PathVariable Long id) {
        timetableService.deleteTimetable(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/conflicts")
    public ResponseEntity<Map<String, Object>> getConflicts(@PathVariable Long id) {
        try {
            List<?> conflicts = conflictDetectionService.getConflictsByTimetable(id);
            long conflictCount = conflictDetectionService.getConflictCount(id);
            return ResponseEntity.ok(Map.of("conflicts", conflicts, "count", conflictCount));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}