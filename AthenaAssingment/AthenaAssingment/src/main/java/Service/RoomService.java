package com.example.timetable.service;

import com.example.timetable.entity.Room;
import com.example.timetable.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;

    public Room createRoom(Room room) {
        return roomRepository.save(room);
    }

    public Optional<Room> getRoomById(Long id) {
        return roomRepository.findById(id);
    }

    public List<Room> getAllRooms() {
        return roomRepository.findAll();
    }

    public List<Room> getRoomsByInstitution(Long institutionId) {
        return roomRepository.findByInstitutionId(institutionId);
    }

    public Room updateRoom(Long id, Room room) {
        return roomRepository.findById(id).map(existing -> {
            existing.setName(room.getName());
            existing.setCapacity(room.getCapacity());
            return roomRepository.save(existing);
        }).orElseThrow(() -> new RuntimeException("Room not found"));
    }

    public void deleteRoom(Long id) {
        roomRepository.deleteById(id);
    }
}