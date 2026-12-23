package ru.practicum.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.practicum.request.enums.RequestStatus;

import java.time.LocalDateTime;

@Data
@RequiredArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "requests")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Request {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    // Ссылка на событие: событие хранится в отдельной БД event-service
    @Column(name = "event_id", nullable = false)
    Long eventId;

    // Ссылка на пользователя: пользователь хранится в отдельной БД user-service
    @Column(name = "requester_id", nullable = false)
    Long requesterId;

    @Column(name = "created", nullable = false)
    LocalDateTime created;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    RequestStatus status;
}