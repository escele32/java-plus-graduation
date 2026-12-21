package ru.practicum.event.controllers;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.event.client.EventInternalApi;
import ru.practicum.event.dto.EventInternalDto;
import ru.practicum.event.entity.Event;
import ru.practicum.event.repository.EventRepository;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InternalEventController implements EventInternalApi {
    EventRepository eventRepository;

    @Override
    public ResponseEntity<EventInternalDto> getEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .map(event -> ResponseEntity.ok(toDto(event)))
                // 404 с пустым телом: Feign вернёт ResponseEntity без body, circuit breaker не сработает
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private EventInternalDto toDto(Event event) {
        return EventInternalDto.builder()
                .id(event.getId())
                .initiatorId(event.getInitiatorId())
                .state(event.getState())
                .participantLimit(event.getParticipantLimit())
                .requestModeration(event.getRequestModeration())
                .build();
    }
}
