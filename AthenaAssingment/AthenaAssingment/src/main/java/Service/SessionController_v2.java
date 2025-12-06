package com.example.timetable.controller;

import com.example.timetable.entity.Session;
import com.example.timetable.entity.TimeSlot;
import com.example.timetable.entity.Room;
import com.example.timetable.service.TimetableService;
import com.example.timetable.service.ConflictDetectionService;
import com.example.timetable.repository.SessionRepository;
import com.example.timetable.repository.TimeSlotRepository;
import com.example.timetable.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionRepository sessionRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final RoomRepository roomRepository;
    private final TimetableService timetableService;
    private final ConflictDetectionService conflictDetectionService;

    @GetMapping("/{id}")
    public ResponseEntity<Session> getSession(@PathVariable Long id) {
        return sessionRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/timetable/{timetableId}")
    public ResponseEntity<List<Session>> getSessionsByTimetable(@PathVariable Long timetableId) {
        return ResponseEntity.ok(sessionRepository.findByTimetableId(timetableId));
    }

    // MANUAL EDITING: Update session with validation
    @PutMapping("/{id}")
    public ResponseEntity<?> updateSession(
            @PathVariable Long id,
            @RequestParam Long newTimeSlotId,
            @RequestParam Long newRoomId) {
        
        try {
            Session session = sessionRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Session not found"));

            TimeSlot newTimeSlot = timeSlotRepository.findById(newTimeSlotId)
                    .orElseThrow(() -> new RuntimeException("TimeSlot not found"));

            Room newRoom = roomRepository.findById(newRoomId)
                    .orElseThrow(() -> new RuntimeException("Room not found"));

            // VALIDATE CHANGE before saving
            List<String> validationErrors = conflictDetectionService.validateSessionChange(session, newTimeSlot, newRoom);

            if (!validationErrors.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                        "success", false,
                        "errors", validationErrors
                ));
            }

            // SAVE CHANGE
            Session updated = timetableService.updateSession(id, newTimeSlotId, newRoomId);

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "session", updated,
                    "message", "Session updated successfully"
            ));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        sessionRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}