package ru.practicum.event.client;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ru.practicum.event.dto.EventInternalDto;
import ru.practicum.util.ApiPath;

/**
 * Внутреннее API сервиса событий для остальных сервисов.
 * Реализация: event-service (InternalEventController).
 */
public interface EventInternalApi {

    @GetMapping(ApiPath.INTERNAL + ApiPath.EVENTS + ApiPath.EV_ID)
    ResponseEntity<EventInternalDto> getEvent(@PathVariable Long eventId);
}
