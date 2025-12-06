package com.example.timetable.service;

import com.example.timetable.entity.ClassGroup;
import com.example.timetable.repository.ClassGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ClassGroupService {

    private final ClassGroupRepository classGroupRepository;

    public ClassGroup createClassGroup(ClassGroup classGroup) {
        return classGroupRepository.save(classGroup);
    }

    public Optional<ClassGroup> getClassGroupById(Long id) {
        return classGroupRepository.findById(id);
    }

    public List<ClassGroup> getAllClassGroups() {
        return classGroupRepository.findAll();
    }

    public List<ClassGroup> getClassGroupsByInstitution(Long institutionId) {
        return classGroupRepository.findByInstitutionId(institutionId);
    }

    public ClassGroup updateClassGroup(Long id, ClassGroup classGroup) {
        return classGroupRepository.findById(id).map(existing -> {
            existing.setName(classGroup.getName());
            existing.setSize(classGroup.getSize());
            return classGroupRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("ClassGroup not found"));
    }

    public void deleteClassGroup(Long id) {
        classGroupRepository.deleteById(id);
    }
}