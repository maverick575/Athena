package com.example.timetable.controller;

import com.example.timetable.entity.TimeSlot;
import com.example.timetable.service.TimeSlotService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/time-slots")
@RequiredArgsConstructor
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    @PostMapping
    public ResponseEntity<TimeSlot> createTimeSlot(@RequestBody TimeSlot timeSlot) {
        return ResponseEntity.ok(timeSlotService.createTimeSlot(timeSlot));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TimeSlot> getTimeSlot(@PathVariable Long id) {
        return timeSlotService.getTimeSlotById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<TimeSlot>> getAllTimeSlots() {
        return ResponseEntity.ok(timeSlotService.getAllTimeSlots());
    }

    @GetMapping("/institution/{institutionId}")
    public ResponseEntity<List<TimeSlot>> getTimeSlotsByInstitution(@PathVariable Long institutionId) {
        return ResponseEntity.ok(timeSlotService.getTimeSlotsByInstitution(institutionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TimeSlot> updateTimeSlot(@PathVariable Long id, @RequestBody TimeSlot timeSlot) {
        try {
            return ResponseEntity.ok(timeSlotService.updateTimeSlot(id, timeSlot));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTimeSlot(@PathVariable Long id) {
        timeSlotService.deleteTimeSlot(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/institution/{institutionId}/generate")
    public ResponseEntity<List<TimeSlot>> generateTimeSlots(@PathVariable Long institutionId) {
        try {
            return ResponseEntity.ok(timeSlotService.generateTimeSlots(institutionId));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}