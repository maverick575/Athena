package com.example.timetable.controller;

import com.example.timetable.entity.Instructor;
import com.example.timetable.service.InstructorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/instructors")
@RequiredArgsConstructor
public class InstructorController {

    private final InstructorService instructorService;

    @PostMapping
    public ResponseEntity<Instructor> createInstructor(@RequestBody Instructor instructor) {
        return ResponseEntity.ok(instructorService.createInstructor(instructor));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Instructor> getInstructor(@PathVariable Long id) {
        return instructorService.getInstructorById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Instructor>> getAllInstructors() {
        return ResponseEntity.ok(instructorService.getAllInstructors());
    }

    @GetMapping("/institution/{institutionId}")
    public ResponseEntity<List<Instructor>> getInstructorsByInstitution(@PathVariable Long institutionId) {
        return ResponseEntity.ok(instructorService.getInstructorsByInstitution(institutionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Instructor> updateInstructor(@PathVariable Long id, @RequestBody Instructor instructor) {
        try {
            return ResponseEntity.ok(instructorService.updateInstructor(id, instructor));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInstructor(@PathVariable Long id) {
        instructorService.deleteInstructor(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/availability/{period}")
    public ResponseEntity<Boolean> checkAvailability(@PathVariable Long id, @PathVariable String period) {
        try {
            return ResponseEntity.ok(instructorService.isInstructorAvailable(id, period));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}