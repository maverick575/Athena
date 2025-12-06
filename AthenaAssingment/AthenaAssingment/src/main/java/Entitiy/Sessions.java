package Entitiy;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name = "sessions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sessions {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Timetable timetable;

    @ManyToOne
    private Subject subject;

    @ManyToOne
    private Room room;

    @ManyToOne
    private Instructor instructor;

    @ManyToOne
    private ClassGroup classGroup;

    @ManyToOne
    private TimeSlot timeSlot;
}
package com.example.timetable.entity;



