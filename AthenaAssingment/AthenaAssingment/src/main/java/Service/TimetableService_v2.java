package com.example.timetable.service;

import com.example.timetable.entity.*;
import com.example.timetable.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TimetableService {

    private final TimetableRepository timetableRepository;
    private final SessionRepository sessionRepository;
    private final SubjectRepository subjectRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final RoomRepository roomRepository;
    private final InstitutionRepository institutionRepository;
    private final ConflictDetectionService conflictDetectionService;

    // Create a new timetable version
    public Timetable createTimetable(Long institutionId, String name) {
        Institution institution = institutionRepository.findById(institutionId)
                .orElseThrow(() -> new RuntimeException("Institution not found"));

        Timetable timetable = Timetable.builder()
                .institution(institution)
                .name(name)
                .active(false)
                .build();

        return timetableRepository.save(timetable);
    }

    // Get timetable by ID
    public Optional<Timetable> getTimetableById(Long id) {
        return timetableRepository.findById(id);
    }

    // Get all timetables by institution
    public List<Timetable> getTimetablesByInstitution(Long institutionId) {
        return timetableRepository.findByInstitutionId(institutionId);
    }

    // Get active timetable for institution
    public Optional<Timetable> getActiveTimetable(Long institutionId) {
        return timetableRepository.findByInstitutionIdAndActiveTrue(institutionId);
    }

    // Get all sessions for a timetable
    public List<Session> getSessionsByTimetable(Long timetableId) {
        return sessionRepository.findByTimetableId(timetableId);
    }

    // Update timetable status to active
    public Timetable activateTimetable(Long timetableId) {
        Timetable timetable = timetableRepository.findById(timetableId)
                .orElseThrow(() -> new RuntimeException("Timetable not found"));

        // Deactivate all other timetables for this institution
        List<Timetable> allTimetables = timetableRepository.findByInstitutionId(timetable.getInstitution().getId());
        allTimetables.forEach(t -> t.setActive(false));
        timetableRepository.saveAll(allTimetables);

        // Activate this one
        timetable.setActive(true);
        return timetableRepository.save(timetable);
    }

    // CORE ALGORITHM: Backtracking with Forward Checking
    public Timetable generateTimetable(Long timetableId) {
        Timetable timetable = timetableRepository.findById(timetableId)
                .orElseThrow(() -> new RuntimeException("Timetable not found"));

        Long institutionId = timetable.getInstitution().getId();

        // Fetch all needed data
        List<Subject> subjects = subjectRepository.findAll()
                .stream()
                .filter(s -> s.getClassGroup().getInstitution().getId().equals(institutionId))
                .collect(Collectors.toList());

        List<TimeSlot> timeSlots = timeSlotRepository.findByInstitutionId(institutionId);
        List<Room> rooms = roomRepository.findByInstitutionId(institutionId);

        if (timeSlots.isEmpty()) {
            throw new RuntimeException("No time slots available. Generate time slots first.");
        }

        if (rooms.isEmpty()) {
            throw new RuntimeException("No rooms available. Add rooms first.");
        }

        // Build scheduling nodes: each required session
        List<SchedulingNode> nodes = new ArrayList<>();
        for (Subject subject : subjects) {
            for (int i = 0; i < subject.getSessionsPerWeek(); i++) {
                nodes.add(new SchedulingNode(
                        subject.getId(),
                        subject.getClassGroup().getId(),
                        subject.getInstructor().getId(),
                        subject.getSessionDurationMinutes(),
                        subject
                ));
            }
        }

        // Backtracking algorithm
        Map<SchedulingNode, Assignment> assignments = new HashMap<>();
        boolean success = backtrack(nodes, 0, assignments, timeSlots, rooms, timetable, institutionId);

        if (!success) {
            System.out.println("⚠️ Backtracking could not generate conflict-free timetable");
        }

        // Detect conflicts
        conflictDetectionService.detectConflicts(timetable);

        return timetable;
    }

    // Backtracking with forward checking algorithm
    private boolean backtrack(List<SchedulingNode> nodes, int index,
                             Map<SchedulingNode, Assignment> assignments,
                             List<TimeSlot> timeSlots, List<Room> rooms,
                             Timetable timetable, Long institutionId) {
        // Base case: all nodes assigned
        if (index == nodes.size()) {
            return true;
        }

        SchedulingNode currentNode = nodes.get(index);

        // Get possible assignments for this node (most constrained first)
        List<Assignment> possibleAssignments = getPossibleAssignments(
                currentNode, timeSlots, rooms, assignments
        );

        // Try each possible assignment
        for (Assignment assignment : possibleAssignments) {
            // Tentatively assign
            assignments.put(currentNode, assignment);

            // Create and save session
            Session session = createSessionFromAssignment(currentNode, assignment, timetable);
            Session savedSession = sessionRepository.save(session);

            // Check forward consistency: do neighbors still have valid domains?
            if (isConsistent(assignments, nodes, timeSlots, rooms, index)) {
                // Recursively try to assign remaining nodes
                if (backtrack(nodes, index + 1, assignments, timeSlots, rooms, timetable, institutionId)) {
                    return true;  // Success!
                }
            }

            // Backtrack: remove assignment and session
            assignments.remove(currentNode);
            sessionRepository.delete(savedSession);
        }

        return false;
    }

    // Get possible (timeSlot, room) pairs for a node
    private List<Assignment> getPossibleAssignments(SchedulingNode node, List<TimeSlot> timeSlots,
                                                    List<Room> rooms, Map<SchedulingNode, Assignment> assignments) {
        List<Assignment> possible = new ArrayList<>();

        for (TimeSlot slot : timeSlots) {
            for (Room room : rooms) {
                // Check 1: Room capacity is sufficient for class size
                if (room.getCapacity() < node.subject.getClassGroup().getSize()) {
                    continue;
                }

                // Check 2: No existing overlaps with same room
                boolean roomConflict = false;
                for (SchedulingNode assigned : assignments.keySet()) {
                    Assignment prevAssignment = assignments.get(assigned);
                    if (prevAssignment.room.getId().equals(room.getId())) {
                        if (slotsConflict(slot, prevAssignment.timeSlot)) {
                            roomConflict = true;
                            break;
                        }
                    }
                }
                if (roomConflict) continue;

                // Check 3: No existing overlaps with same instructor
                boolean instructorConflict = false;
                for (SchedulingNode assigned : assignments.keySet()) {
                    if (assigned.instructorId.equals(node.instructorId)) {
                        Assignment prevAssignment = assignments.get(assigned);
                        if (slotsConflict(slot, prevAssignment.timeSlot)) {
                            instructorConflict = true;
                            break;
                        }
                    }
                }
                if (instructorConflict) continue;

                // Check 4: No existing overlaps with same class group
                boolean classConflict = false;
                for (SchedulingNode assigned : assignments.keySet()) {
                    if (assigned.classGroupId.equals(node.classGroupId)) {
                        Assignment prevAssignment = assignments.get(assigned);
                        if (slotsConflict(slot, prevAssignment.timeSlot)) {
                            classConflict = true;
                            break;
                        }
                    }
                }
                if (classConflict) continue;

                // All checks passed
                possible.add(new Assignment(slot, room));
            }
        }

        return possible;
    }

    // Check if two time slots overlap (same day AND overlapping times)
    private boolean slotsConflict(TimeSlot slot1, TimeSlot slot2) {
        // Different days: no conflict
        if (slot1.getDayOfWeek() != slot2.getDayOfWeek()) {
            return false;
        }

        // Same day: check time overlap
        return !(slot1.getEndTime().isBefore(slot2.getStartTime()) ||
                 slot2.getEndTime().isBefore(slot1.getStartTime()));
    }

    // Forward checking: ensure unassigned nodes still have valid domains
    private boolean isConsistent(Map<SchedulingNode, Assignment> assignments,
                                List<SchedulingNode> nodes, List<TimeSlot> timeSlots,
                                List<Room> rooms, int currentIndex) {
        // Check that all remaining nodes have at least one valid assignment
        for (int i = currentIndex + 1; i < nodes.size(); i++) {
            List<Assignment> possible = getPossibleAssignments(nodes.get(i), timeSlots, rooms, assignments);
            if (possible.isEmpty()) {
                return false;  // Domain wipeout: backtrack
            }
        }
        return true;
    }

    // Create Session entity from assignment
    private Session createSessionFromAssignment(SchedulingNode node, Assignment assignment, Timetable timetable) {
        return Session.builder()
                .timetable(timetable)
                .subject(node.subject)
                .timeSlot(assignment.timeSlot)
                .room(assignment.room)
                .instructor(node.subject.getInstructor())
                .classGroup(node.subject.getClassGroup())
                .build();
    }

    // Manual session editing with immediate validation
    public Session updateSession(Long sessionId, Long newTimeSlotId, Long newRoomId) {
        Session session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Session not found"));

        TimeSlot newTimeSlot = timeSlotRepository.findById(newTimeSlotId)
                .orElseThrow(() -> new RuntimeException("TimeSlot not found"));

        Room newRoom = roomRepository.findById(newRoomId)
                .orElseThrow(() -> new RuntimeException("Room not found"));

        // Validate room capacity
        if (newRoom.getCapacity() < session.getClassGroup().getSize()) {
            throw new RuntimeException("Room capacity insufficient for class group size");
        }

        // Update session
        session.setTimeSlot(newTimeSlot);
        session.setRoom(newRoom);
        Session updated = sessionRepository.save(session);

        // Immediately re-detect conflicts for this timetable
        conflictDetectionService.detectConflicts(session.getTimetable());

        return updated;
    }

    // Delete timetable and its sessions
    public void deleteTimetable(Long timetableId) {
        List<Session> sessions = sessionRepository.findByTimetableId(timetableId);
        sessionRepository.deleteAll(sessions);
        timetableRepository.deleteById(timetableId);
    }

    // Helper class for scheduling nodes
    public static class SchedulingNode {
        public Long subjectId;
        public Long classGroupId;
        public Long instructorId;
        public Integer duration;
        public Subject subject;

        public SchedulingNode(Long subjectId, Long classGroupId, Long instructorId, Integer duration, Subject subject) {
            this.subjectId = subjectId;
            this.classGroupId = classGroupId;
            this.instructorId = instructorId;
            this.duration = duration;
            this.subject = subject;
        }
    }

    // Helper class for assignments
    public static class Assignment {
        public TimeSlot timeSlot;
        public Room room;

        public Assignment(TimeSlot timeSlot, Room room) {
            this.timeSlot = timeSlot;
            this.room = room;
        }
    }
}