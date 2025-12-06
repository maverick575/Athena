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

    // Main generation algorithm: Backtracking with Forward Checking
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

        // Build assignment nodes: each required session
        List<SchedulingNode> nodes = new ArrayList<>();
        for (Subject subject : subjects) {
            for (int i = 0; i < subject.getSessionsPerWeek(); i++) {
                nodes.add(new SchedulingNode(
                        subject.getId(),
                        subject.getClassGroup().getId(),
                        subject.getInstructor().getId(),
                        subject.getSessionDurationMinutes()
                ));
            }
        }

        // Backtracking algorithm
        Map<SchedulingNode, Assignment> assignments = new HashMap<>();
        boolean success = backtrack(nodes, 0, assignments, timeSlots, rooms, subjects, timetable, institutionId);

        if (!success) {
            System.out.println("Backtracking failed: Could not generate conflict-free timetable");
        }

        // Detect conflicts
        conflictDetectionService.detectConflicts(timetable);

        return timetable;
    }

    // Backtracking with forward checking
    private boolean backtrack(List<SchedulingNode> nodes, int index, 
                             Map<SchedulingNode, Assignment> assignments,
                             List<TimeSlot> timeSlots, List<Room> rooms,
                             List<Subject> subjects, Timetable timetable, Long institutionId) {
        // Base case: all nodes assigned
        if (index == nodes.size()) {
            return true;
        }

        SchedulingNode currentNode = nodes.get(index);

        // Get possible assignments for this node
        List<Assignment> possibleAssignments = getPossibleAssignments(
                currentNode, timeSlots, rooms, assignments, subjects
        );

        for (Assignment assignment : possibleAssignments) {
            // Try this assignment
            assignments.put(currentNode, assignment);

            // Create session
            Session session = createSessionFromAssignment(currentNode, assignment, timetable, subjects);
            Session savedSession = sessionRepository.save(session);

            // Check if forward checking passes (neighbors still have valid domains)
            if (isConsistent(assignments, nodes, timeSlots, rooms, subjects, index)) {
                if (backtrack(nodes, index + 1, assignments, timeSlots, rooms, subjects, timetable, institutionId)) {
                    return true;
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
                                                    List<Room> rooms, Map<SchedulingNode, Assignment> assignments,
                                                    List<Subject> subjects) {
        List<Assignment> possible = new ArrayList<>();

        for (TimeSlot slot : timeSlots) {
            for (Room room : rooms) {
                // Check if room capacity is sufficient
                Subject subject = subjects.stream()
                        .filter(s -> s.getId().equals(node.subjectId))
                        .findFirst()
                        .orElse(null);

                if (subject != null && room.getCapacity() >= subject.getClassGroup().getSize()) {
                    // Check if assignment is valid (no existing overlap)
                    boolean validAssignment = true;

                    for (SchedulingNode assigned : assignments.keySet()) {
                        Assignment prevAssignment = assignments.get(assigned);
                        if (slotsConflict(slot, prevAssignment.timeSlot, node, assigned)) {
                            validAssignment = false;
                            break;
                        }
                    }

                    if (validAssignment) {
                        possible.add(new Assignment(slot, room));
                    }
                }
            }
        }

        return possible;
    }

    // Check if two time slots conflict for the same instructor/class/room
    private boolean slotsConflict(TimeSlot slot1, TimeSlot slot2, SchedulingNode node1, SchedulingNode node2) {
        // Same day and overlapping time
        if (slot1.getDayOfWeek() == slot2.getDayOfWeek()) {
            boolean timeOverlap = !(slot1.getEndTime().isBefore(slot2.getStartTime()) || 
                                    slot2.getEndTime().isBefore(slot1.getStartTime()));

            if (timeOverlap) {
                // Conflict if same instructor or same class group
                return node1.instructorId.equals(node2.instructorId) || 
                       node1.classGroupId.equals(node2.classGroupId);
            }
        }
        return false;
    }

    // Forward checking: ensure neighbors still have valid domains
    private boolean isConsistent(Map<SchedulingNode, Assignment> assignments,
                                List<SchedulingNode> nodes, List<TimeSlot> timeSlots,
                                List<Room> rooms, List<Subject> subjects, int currentIndex) {
        // Simple check: all remaining nodes have at least one valid assignment
        for (int i = currentIndex + 1; i < nodes.size(); i++) {
            List<Assignment> possible = getPossibleAssignments(nodes.get(i), timeSlots, rooms, assignments, subjects);
            if (possible.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // Create Session entity from assignment
    private Session createSessionFromAssignment(SchedulingNode node, Assignment assignment,
                                               Timetable timetable, List<Subject> subjects) {
        Subject subject = subjects.stream()
                .filter(s -> s.getId().equals(node.subjectId))
                .findFirst()
                .orElseThrow();

        return Session.builder()
                .timetable(timetable)
                .subject(subject)
                .timeSlot(assignment.timeSlot)
                .room(assignment.room)
                .instructor(subject.getInstructor())
                .classGroup(subject.getClassGroup())
                .build();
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

        public SchedulingNode(Long subjectId, Long classGroupId, Long instructorId, Integer duration) {
            this.subjectId = subjectId;
            this.classGroupId = classGroupId;
            this.instructorId = instructorId;
            this.duration = duration;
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