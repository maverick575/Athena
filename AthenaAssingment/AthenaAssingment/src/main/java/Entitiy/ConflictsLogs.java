package Entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "conflict_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConflictsLogs {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Timetable timetable;

    private String conflictType;   // ROOM_OVERLAP, INSTRUCTOR_OVERLAP, etc.

    @ManyToOne
    private Session session;

    private String message;
}
