package com.example.timetable.service;

import com.example.timetable.entity.Subject;
import com.example.timetable.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;

    public Subject createSubject(Subject subject) {
        return subjectRepository.save(subject);
    }

    public Optional<Subject> getSubjectById(Long id) {
        return subjectRepository.findById(id);
    }

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public List<Subject> getSubjectsByClassGroup(Long classGroupId) {
        return subjectRepository.findByClassGroupId(classGroupId);
    }

    public List<Subject> getSubjectsByInstructor(Long instructorId) {
        return subjectRepository.findByInstructorId(instructorId);
    }

    public Subject updateSubject(Long id, Subject subject) {
        return subjectRepository.findById(id).map(existing -> {
            existing.setName(subject.getName());
            existing.setSessionDurationMinutes(subject.getSessionDurationMinutes());
            existing.setSessionsPerWeek(subject.getSessionsPerWeek());
            existing.setInstructor(subject.getInstructor());
            existing.setClassGroup(subject.getClassGroup());
            return subjectRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("Subject not found"));
    }

    public void deleteSubject(Long id) {
        subjectRepository.deleteById(id);
    }
}