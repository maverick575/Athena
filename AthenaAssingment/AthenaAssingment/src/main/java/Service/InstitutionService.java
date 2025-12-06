package com.example.timetable.service;

import com.example.timetable.entity.Institution;
import com.example.timetable.repository.InstitutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class InstitutionService {

    private final InstitutionRepository institutionRepository;

    public Institution createInstitution(Institution institution) {
        return institutionRepository.save(institution);
    }

    public Optional<Institution> getInstitutionById(Long id) {
        return institutionRepository.findById(id);
    }

    public List<Institution> getAllInstitutions() {
        return institutionRepository.findAll();
    }

    public Institution updateInstitution(Long id, Institution institution) {
        return institutionRepository.findById(id).map(existing -> {
            existing.setName(institution.getName());
            existing.setDayStartTime(institution.getDayStartTime());
            existing.setDayEndTime(institution.getDayEndTime());
            existing.setSlotMinutes(institution.getSlotMinutes());
            return institutionRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("Institution not found"));
    }

    public void deleteInstitution(Long id) {
        institutionRepository.deleteById(id);
    }

    public Institution getInstitutionConfig(Long institutionId) {
        return institutionRepository.findById(institutionId)
                .orElseThrow(() -> new RuntimeException("Institution not found"));
    }
}