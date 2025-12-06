package com.example.timetable.service;

import com.example.timetable.entity.Instructor;
import com.example.timetable.repository.InstructorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class InstructorService {

    private final InstructorRepository instructorRepository;

    public Instructor createInstructor(Instructor instructor) {
        return instructorRepository.save(instructor);
    }

    public Optional<Instructor> getInstructorById(Long id) {
        return instructorRepository.findById(id);
    }

    public List<Instructor> getAllInstructors() {
        return instructorRepository.findAll();
    }

    public List<Instructor> getInstructorsByInstitution(Long institutionId) {
        return instructorRepository.findByInstitutionId(institutionId);
    }

    public Instructor updateInstructor(Long id, Instructor instructor) {
        return instructorRepository.findById(id).map(existing -> {
            existing.setName(instructor.getName());
            existing.setAvailableMorning(instructor.getAvailableMorning());
            existing.setAvailableAfternoon(instructor.getAvailableAfternoon());
            return instructorRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("Instructor not found"));
    }

    public void deleteInstructor(Long id) {
        instructorRepository.deleteById(id);
    }

    public boolean isInstructorAvailable(Long instructorId, String period) {
        Instructor instructor = instructorRepository.findById(instructorId)
                .orElseThrow(() -> new RuntimeException("Instructor not found"));
        
        if ("MORNING".equalsIgnoreCase(period)) {
            return instructor.getAvailableMorning() != null && instructor.getAvailableMorning();
        } else if ("AFTERNOON".equalsIgnoreCase(period)) {
            return instructor.getAvailableAfternoon() != null && instructor.getAvailableAfternoon();
        }
        return false;
    }
}