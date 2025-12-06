package com.example.timetable.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "class_groups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class classGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private Integer size;

    @ManyToOne
    private Institution institution;
}
