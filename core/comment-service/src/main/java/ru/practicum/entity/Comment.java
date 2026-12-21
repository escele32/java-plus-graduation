package ru.practicum.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.LocalDateTime;

@Entity
@Table(name = "comments")
@Getter
@Setter
@Builder
@RequiredArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 2000)
    String text;

    @Column(name = "event_id", nullable = false)
    Long eventId;

    @Column(name = "author_id", nullable = false)
    Long authorId;

    @Column(nullable = false)
    LocalDateTime created;

    @Column
    LocalDateTime updated;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    CommentStatus status;
}
