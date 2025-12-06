package com.example.timetable.controller;

import com.example.timetable.entity.Subject;
import com.example.timetable.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @PostMapping
    public ResponseEntity<Subject> createSubject(@RequestBody Subject subject) {
        return ResponseEntity.ok(subjectService.createSubject(subject));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subject> getSubject(@PathVariable Long id) {
        return subjectService.getSubjectById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Subject>> getAllSubjects() {
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    @GetMapping("/class-group/{classGroupId}")
    public ResponseEntity<List<Subject>> getSubjectsByClassGroup(@PathVariable Long classGroupId) {
        return ResponseEntity.ok(subjectService.getSubjectsByClassGroup(classGroupId));
    }

    @GetMapping("/instructor/{instructorId}")
    public ResponseEntity<List<Subject>> getSubjectsByInstructor(@PathVariable Long instructorId) {
        return ResponseEntity.ok(subjectService.getSubjectsByInstructor(instructorId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Subject> updateSubject(@PathVariable Long id, @RequestBody Subject subject) {
        try {
            return ResponseEntity.ok(subjectService.updateSubject(id, subject));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubject(@PathVariable Long id) {
        subjectService.deleteSubject(id);
        return ResponseEntity.noContent().build();
    }
}