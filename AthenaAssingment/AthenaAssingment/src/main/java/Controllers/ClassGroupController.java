package com.example.timetable.controller;

import com.example.timetable.entity.ClassGroup;
import com.example.timetable.service.ClassGroupService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/class-groups")
@RequiredArgsConstructor
public class ClassGroupController {

    private final ClassGroupService classGroupService;

    @PostMapping
    public ResponseEntity<ClassGroup> createClassGroup(@RequestBody ClassGroup classGroup) {
        return ResponseEntity.ok(classGroupService.createClassGroup(classGroup));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassGroup> getClassGroup(@PathVariable Long id) {
        return classGroupService.getClassGroupById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<ClassGroup>> getAllClassGroups() {
        return ResponseEntity.ok(classGroupService.getAllClassGroups());
    }

    @GetMapping("/institution/{institutionId}")
    public ResponseEntity<List<ClassGroup>> getClassGroupsByInstitution(@PathVariable Long institutionId) {
        return ResponseEntity.ok(classGroupService.getClassGroupsByInstitution(institutionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClassGroup> updateClassGroup(@PathVariable Long id, @RequestBody ClassGroup classGroup) {
        try {
            return ResponseEntity.ok(classGroupService.updateClassGroup(id, classGroup));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClassGroup(@PathVariable Long id) {
        classGroupService.deleteClassGroup(id);
        return ResponseEntity.noContent().build();
    }
}