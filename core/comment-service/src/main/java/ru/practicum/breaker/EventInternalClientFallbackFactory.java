package ru.practicum.breaker;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import ru.practicum.event.dto.EventInternalDto;
import ru.practicum.exception.ServiceUnavailableException;
import ru.practicum.feign.EventInternalClient;

@Component
@Slf4j
public class EventInternalClientFallbackFactory implements FallbackFactory<EventInternalClient> {

    @Override
    public EventInternalClient create(Throwable cause) {
        log.warn("event-service недоступен: {}", cause.getMessage());

        return new EventInternalClient() {
            @Override
            public ResponseEntity<EventInternalDto> getEvent(Long eventId) {
                throw new ServiceUnavailableException("event-service is temporarily unavailable");
            }
        };
    }
}
