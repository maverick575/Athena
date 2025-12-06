package com.example.timetable.repository;

import com.example.timetable.entity.ConflictLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConflictLogRepository extends JpaRepository<ConflictLog, Long> {
    List<ConflictLog> findByTimetableId(Long timetableId);
}