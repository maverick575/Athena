package com.example.timetable.repository;

import com.example.timetable.entity.ConstraintRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConstraintRuleRepository extends JpaRepository<ConstraintRule, Long> {
    List<ConstraintRule> findByInstitutionId(Long institutionId);
}