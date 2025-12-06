package com.example.timetable.repository;

import com.example.timetable.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findByTimetableId(Long timetableId);
    List<Session> findByInstructorId(Long instructorId);
    List<Session> findByRoomId(Long roomId);
    List<Session> findByClassGroupId(Long classGroupId);
    List<Session> findByTimeSlotId(Long timeSlotId);
}