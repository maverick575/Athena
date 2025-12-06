package com.example.timetable.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "constraints")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Constraints {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String type;      // HARD / SOFT
    private String code;      // e.g. NO_EVENING_CLASSES
    private String description;

    @Lob
    private String config;    // JSON/text config

    @ManyToOne
    private Institution institution;
}
