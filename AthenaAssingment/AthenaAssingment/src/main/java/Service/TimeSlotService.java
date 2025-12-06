package com.example.timetable.service;

import com.example.timetable.entity.TimeSlot;
import com.example.timetable.entity.Institution;
import com.example.timetable.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class TimeSlotService {

    private final TimeSlotRepository timeSlotRepository;
    private final InstitutionService institutionService;

    public TimeSlot createTimeSlot(TimeSlot timeSlot) {
        return timeSlotRepository.save(timeSlot);
    }

    public Optional<TimeSlot> getTimeSlotById(Long id) {
        return timeSlotRepository.findById(id);
    }

    public List<TimeSlot> getAllTimeSlots() {
        return timeSlotRepository.findAll();
    }

    public List<TimeSlot> getTimeSlotsByInstitution(Long institutionId) {
        return timeSlotRepository.findByInstitutionId(institutionId);
    }

    public TimeSlot updateTimeSlot(Long id, TimeSlot timeSlot) {
        return timeSlotRepository.findById(id).map(existing -> {
            existing.setDayOfWeek(timeSlot.getDayOfWeek());
            existing.setStartTime(timeSlot.getStartTime());
            existing.setEndTime(timeSlot.getEndTime());
            return timeSlotRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("TimeSlot not found"));
    }

    public void deleteTimeSlot(Long id) {
        timeSlotRepository.deleteById(id);
    }

    // Generate time slots based on institution settings
    public List<TimeSlot> generateTimeSlots(Long institutionId) {
        Institution institution = institutionService.getInstitutionConfig(institutionId);
        List<TimeSlot> slots = new ArrayList<>();

        LocalTime dayStart = institution.getDayStartTime();
        LocalTime dayEnd = institution.getDayEndTime();
        Integer slotMinutes = institution.getSlotMinutes();

        // Generate slots for each day of the week
        for (DayOfWeek day : DayOfWeek.values()) {
            LocalTime currentStart = dayStart;

            while (currentStart.plusMinutes(slotMinutes).isBefore(dayEnd) || 
                   currentStart.plusMinutes(slotMinutes).equals(dayEnd)) {
                LocalTime currentEnd = currentStart.plusMinutes(slotMinutes);

                TimeSlot slot = TimeSlot.builder()
                        .dayOfWeek(day)
                        .startTime(currentStart)
                        .endTime(currentEnd)
                        .institution(institution)
                        .build();

                slots.add(timeSlotRepository.save(slot));
                currentStart = currentEnd;
            }
        }

        return slots;
    }
}