package com.example.timetable.service;

import com.example.timetable.entity.*;
import com.example.timetable.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConflictDetectionService {

    private final SessionRepository sessionRepository;
    private final ConflictLogRepository conflictLogRepository;
    private final InstitutionRepository institutionRepository;
    private final ConstraintRuleRepository constraintRuleRepository;

    // Main conflict detection method
    public void detectConflicts(Timetable timetable) {
        // Clear previous conflict logs
        List<ConflictLog> previousLogs = conflictLogRepository.findByTimetableId(timetable.getId());
        conflictLogRepository.deleteAll(previousLogs);

        // Get all sessions for this timetable
        List<Session> sessions = sessionRepository.findByTimetableId(timetable.getId());

        // Check various conflict types
        checkRoomOverlaps(sessions, timetable);
        checkInstructorOverlaps(sessions, timetable);
        checkClassGroupOverlaps(sessions, timetable);
        checkCapacityViolations(sessions, timetable);
        checkRestrictedHours(sessions, timetable);
    }

    // Check room overlap conflicts
    private void checkRoomOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same room and overlapping time
                if (s1.getRoom().getId().equals(s2.getRoom().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "ROOM_OVERLAP",
                                    "Room " + s1.getRoom().getName() + " is double-booked at " + s1.getTimeSlot().getStartTime());
                        }
                    }
                }
            }
        }
    }

    // Check instructor overlap conflicts
    private void checkInstructorOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same instructor and overlapping time
                if (s1.getInstructor().getId().equals(s2.getInstructor().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "INSTRUCTOR_OVERLAP",
                                    "Instructor " + s1.getInstructor().getName() + " is double-booked at " + s1.getTimeSlot().getStartTime());
                        }
                    }
                }
            }
        }
    }

    // Check class group overlap conflicts
    private void checkClassGroupOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same class group and overlapping time
                if (s1.getClassGroup().getId().equals(s2.getClassGroup().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "CLASS_GROUP_OVERLAP",
                                    "Class group " + s1.getClassGroup().getName() + " has multiple sessions at " + s1.getTimeSlot().getStartTime());
                        }
                    }
                }
            }
        }
    }

    // Check room capacity violations
    private void checkCapacityViolations(List<Session> sessions, Timetable timetable) {
        for (Session session : sessions) {
            Integer classSize = session.getClassGroup().getSize();
            Integer roomCapacity = session.getRoom().getCapacity();

            if (classSize > roomCapacity) {
                logConflict(timetable, session, "CAPACITY_VIOLATION",
                        "Class group size (" + classSize + ") exceeds room capacity (" + roomCapacity + ")");
            }
        }
    }

    // Check restricted hours violations
    private void checkRestrictedHours(List<Session> sessions, Timetable timetable) {
        Institution institution = timetable.getInstitution();
        LocalTime dayEnd = institution.getDayEndTime();

        List<ConstraintRule> constraints = constraintRuleRepository.findByInstitutionId(institution.getId());

        for (Session session : sessions) {
            LocalTime sessionEnd = session.getTimeSlot().getEndTime();

            // Check if session ends after working hours
            if (sessionEnd.isAfter(dayEnd)) {
                logConflict(timetable, session, "RESTRICTED_HOURS",
                        "Session at " + session.getTimeSlot().getStartTime() + " extends beyond working hours");
            }

            // Check constraint rules
            for (ConstraintRule constraint : constraints) {
                if ("NO_EVENING_CLASSES".equals(constraint.getCode())) {
                    LocalTime eveningStart = LocalTime.of(17, 0); // 5 PM
                    if (session.getTimeSlot().getStartTime().isAfter(eveningStart)) {
                        logConflict(timetable, session, "RESTRICTED_HOURS",
                                "Evening classes not allowed: " + constraint.getDescription());
                    }
                }
            }
        }
    }

    // Helper: check if two time slots overlap
    private boolean timesOverlap(TimeSlot slot1, TimeSlot slot2) {
        return !(slot1.getEndTime().isBefore(slot2.getStartTime()) || 
                 slot2.getEndTime().isBefore(slot1.getStartTime()));
    }

    // Helper: log a conflict
    private void logConflict(Timetable timetable, Session session, String conflictType, String message) {
        ConflictLog log = ConflictLog.builder()
                .timetable(timetable)
                .session(session)
                .conflictType(conflictType)
                .message(message)
                .build();

        conflictLogRepository.save(log);
    }

    // Get all conflicts for a timetable
    public List<ConflictLog> getConflictsByTimetable(Long timetableId) {
        return conflictLogRepository.findByTimetableId(timetableId);
    }

    // Get conflict count
    public long getConflictCount(Long timetableId) {
        return conflictLogRepository.findByTimetableId(timetableId).size();
    }
}