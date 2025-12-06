package com.example.timetable.repository;

import com.example.timetable.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    List<Subject> findByClassGroupId(Long classGroupId);
    List<Subject> findByInstructorId(Long instructorId);
}