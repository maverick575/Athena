package com.example.timetable.controller;

import com.example.timetable.entity.ConstraintRule;
import com.example.timetable.repository.ConstraintRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/constraints")
@RequiredArgsConstructor
public class ConstraintRuleController {

    private final ConstraintRuleRepository constraintRuleRepository;

    @PostMapping
    public ResponseEntity<ConstraintRule> createConstraint(@RequestBody ConstraintRule constraint) {
        return ResponseEntity.ok(constraintRuleRepository.save(constraint));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConstraintRule> getConstraint(@PathVariable Long id) {
        return constraintRuleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<ConstraintRule>> getAllConstraints() {
        return ResponseEntity.ok(constraintRuleRepository.findAll());
    }

    @GetMapping("/institution/{institutionId}")
    public ResponseEntity<List<ConstraintRule>> getConstraintsByInstitution(@PathVariable Long institutionId) {
        return ResponseEntity.ok(constraintRuleRepository.findByInstitutionId(institutionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConstraintRule> updateConstraint(@PathVariable Long id, @RequestBody ConstraintRule constraint) {
        return constraintRuleRepository.findById(id).map(existing -> {
            existing.setType(constraint.getType());
            existing.setCode(constraint.getCode());
            existing.setDescription(constraint.getDescription());
            existing.setConfig(constraint.getConfig());
            return ResponseEntity.ok(constraintRuleRepository.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConstraint(@PathVariable Long id) {
        constraintRuleRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}