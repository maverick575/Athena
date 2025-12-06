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

    // MAIN: Detect ALL conflicts in timetable
    public void detectConflicts(Timetable timetable) {
        // Clear previous conflict logs
        List<ConflictLog> previousLogs = conflictLogRepository.findByTimetableId(timetable.getId());
        conflictLogRepository.deleteAll(previousLogs);

        // Get all sessions for this timetable
        List<Session> sessions = sessionRepository.findByTimetableId(timetable.getId());

        // Run all conflict checks
        checkRoomOverlaps(sessions, timetable);
        checkInstructorOverlaps(sessions, timetable);
        checkClassGroupOverlaps(sessions, timetable);
        checkCapacityViolations(sessions, timetable);
        checkRestrictedHours(sessions, timetable);
    }

    // 1. CHECK ROOM OVERLAPS
    private void checkRoomOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same room + same day + overlapping times = CONFLICT
                if (s1.getRoom().getId().equals(s2.getRoom().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "ROOM_OVERLAP",
                                    "Room " + s1.getRoom().getName() + " is double-booked: " +
                                    s1.getTimeSlot().getStartTime() + " - " + s1.getTimeSlot().getEndTime());
                        }
                    }
                }
            }
        }
    }

    // 2. CHECK INSTRUCTOR OVERLAPS
    private void checkInstructorOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same instructor + same day + overlapping times = CONFLICT
                if (s1.getInstructor().getId().equals(s2.getInstructor().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "INSTRUCTOR_OVERLAP",
                                    "Instructor " + s1.getInstructor().getName() + " is teaching two classes simultaneously: " +
                                    s1.getTimeSlot().getStartTime() + " - " + s1.getTimeSlot().getEndTime());
                        }
                    }
                }
            }
        }
    }

    // 3. CHECK CLASS GROUP OVERLAPS
    private void checkClassGroupOverlaps(List<Session> sessions, Timetable timetable) {
        for (int i = 0; i < sessions.size(); i++) {
            for (int j = i + 1; j < sessions.size(); j++) {
                Session s1 = sessions.get(i);
                Session s2 = sessions.get(j);

                // Same class group + same day + overlapping times = CONFLICT
                if (s1.getClassGroup().getId().equals(s2.getClassGroup().getId())) {
                    if (s1.getTimeSlot().getDayOfWeek() == s2.getTimeSlot().getDayOfWeek()) {
                        if (timesOverlap(s1.getTimeSlot(), s2.getTimeSlot())) {
                            logConflict(timetable, s1, "CLASS_GROUP_OVERLAP",
                                    "Class group " + s1.getClassGroup().getName() + " has multiple sessions at same time: " +
                                    s1.getTimeSlot().getStartTime() + " - " + s1.getTimeSlot().getEndTime());
                        }
                    }
                }
            }
        }
    }

    // 4. CHECK CAPACITY VIOLATIONS
    private void checkCapacityViolations(List<Session> sessions, Timetable timetable) {
        for (Session session : sessions) {
            Integer classSize = session.getClassGroup().getSize();
            Integer roomCapacity = session.getRoom().getCapacity();

            if (classSize > roomCapacity) {
                logConflict(timetable, session, "CAPACITY_VIOLATION",
                        "Class group size (" + classSize + ") exceeds room capacity (" + 
                        roomCapacity + ") for room " + session.getRoom().getName());
            }
        }
    }

    // 5. CHECK RESTRICTED HOURS
    private void checkRestrictedHours(List<Session> sessions, Timetable timetable) {
        Institution institution = timetable.getInstitution();
        LocalTime dayEnd = institution.getDayEndTime();
        LocalTime dayStart = institution.getDayStartTime();

        List<ConstraintRule> constraints = constraintRuleRepository.findByInstitutionId(institution.getId());

        for (Session session : sessions) {
            LocalTime sessionStart = session.getTimeSlot().getStartTime();
            LocalTime sessionEnd = session.getTimeSlot().getEndTime();

            // Check 1: Session ends after working hours
            if (sessionEnd.isAfter(dayEnd)) {
                logConflict(timetable, session, "RESTRICTED_HOURS",
                        "Session ends at " + sessionEnd + " which is after working hours end at " + dayEnd);
            }

            // Check 2: Session starts before working hours
            if (sessionStart.isBefore(dayStart)) {
                logConflict(timetable, session, "RESTRICTED_HOURS",
                        "Session starts at " + sessionStart + " which is before working hours start at " + dayStart);
            }

            // Check 3: Custom constraint rules
            for (ConstraintRule constraint : constraints) {
                if ("NO_EVENING_CLASSES".equals(constraint.getCode())) {
                    LocalTime eveningStart = LocalTime.of(17, 0); // 5 PM
                    if (sessionStart.isAfter(eveningStart) || sessionStart.equals(eveningStart)) {
                        logConflict(timetable, session, "RESTRICTED_HOURS",
                                "Evening classes not allowed after 5:00 PM: " + constraint.getDescription());
                    }
                }
                if ("NO_MORNING_CLASSES".equals(constraint.getCode())) {
                    LocalTime morningEnd = LocalTime.of(10, 0); // 10 AM
                    if (sessionStart.isBefore(morningEnd)) {
                        logConflict(timetable, session, "RESTRICTED_HOURS",
                                "Morning classes not allowed before 10:00 AM: " + constraint.getDescription());
                    }
                }
            }
        }
    }

    // HELPER: Check if two time slots overlap
    private boolean timesOverlap(TimeSlot slot1, TimeSlot slot2) {
        return !(slot1.getEndTime().isBefore(slot2.getStartTime()) ||
                 slot2.getEndTime().isBefore(slot1.getStartTime()));
    }

    // HELPER: Log a conflict
    private void logConflict(Timetable timetable, Session session, String conflictType, String message) {
        ConflictLog log = ConflictLog.builder()
                .timetable(timetable)
                .session(session)
                .conflictType(conflictType)
                .message(message)
                .build();

        conflictLogRepository.save(log);
    }

    // RETRIEVE: Get all conflicts for a timetable
    public List<ConflictLog> getConflictsByTimetable(Long timetableId) {
        return conflictLogRepository.findByTimetableId(timetableId);
    }

    // RETRIEVE: Get conflict count
    public long getConflictCount(Long timetableId) {
        return conflictLogRepository.findByTimetableId(timetableId).size();
    }

    // RETRIEVE: Get conflicts grouped by type
    public Map<String, List<ConflictLog>> getConflictsByType(Long timetableId) {
        List<ConflictLog> allConflicts = getConflictsByTimetable(timetableId);
        return allConflicts.stream()
                .collect(Collectors.groupingBy(ConflictLog::getConflictType));
    }

    // CHECK: Validate a single session change before saving
    public List<String> validateSessionChange(Session session, TimeSlot newTimeSlot, Room newRoom) {
        List<String> errors = new ArrayList<>();

        // Check 1: Room capacity
        if (newRoom.getCapacity() < session.getClassGroup().getSize()) {
            errors.add("Room capacity (" + newRoom.getCapacity() + ") insufficient for class size (" + 
                      session.getClassGroup().getSize() + ")");
        }

        // Check 2: Room overlap
        List<Session> roomSessions = sessionRepository.findByRoomId(newRoom.getId());
        for (Session other : roomSessions) {
            if (!other.getId().equals(session.getId())) {
                if (other.getTimeSlot().getDayOfWeek() == newTimeSlot.getDayOfWeek()) {
                    if (timesOverlap(newTimeSlot, other.getTimeSlot())) {
                        errors.add("Room " + newRoom.getName() + " is already booked at this time");
                    }
                }
            }
        }

        // Check 3: Instructor overlap
        List<Session> instructorSessions = sessionRepository.findByInstructorId(session.getInstructor().getId());
        for (Session other : instructorSessions) {
            if (!other.getId().equals(session.getId())) {
                if (other.getTimeSlot().getDayOfWeek() == newTimeSlot.getDayOfWeek()) {
                    if (timesOverlap(newTimeSlot, other.getTimeSlot())) {
                        errors.add("Instructor is already teaching another class at this time");
                    }
                }
            }
        }

        // Check 4: Class group overlap
        List<Session> classSessions = sessionRepository.findByClassGroupId(session.getClassGroup().getId());
        for (Session other : classSessions) {
            if (!other.getId().equals(session.getId())) {
                if (other.getTimeSlot().getDayOfWeek() == newTimeSlot.getDayOfWeek()) {
                    if (timesOverlap(newTimeSlot, other.getTimeSlot())) {
                        errors.add("Class group already has another session at this time");
                    }
                }
            }
        }

        return errors;
    }
}