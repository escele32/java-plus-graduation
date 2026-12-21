package ru.practicum.event.breaker;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import ru.practicum.event.feign.RequestInternalClient;
import ru.practicum.exception.ServiceUnavailableException;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.request.dto.RequestStatusUpdateDto;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class RequestInternalClientFallbackFactory implements FallbackFactory<RequestInternalClient> {

    @Override
    public RequestInternalClient create(Throwable cause) {
        log.warn("request-service недоступен: {}", cause.getMessage());

        return new RequestInternalClient() {
            @Override
            public ResponseEntity<Map<Long, Long>> countConfirmedByEventIds(List<Long> eventIds) {
                throw new ServiceUnavailableException("request-service is temporarily unavailable");
            }

            @Override
            public ResponseEntity<Long> countConfirmedRequests(Long eventId) {
                throw new ServiceUnavailableException("request-service is temporarily unavailable");
            }

            @Override
            public ResponseEntity<List<RequestResponseDto>> getEventRequests(Long eventId) {
                throw new ServiceUnavailableException("request-service is temporarily unavailable");
            }

            @Override
            public ResponseEntity<List<RequestResponseDto>> getRequestsByIds(Long eventId, List<Long> requestIds) {
                throw new ServiceUnavailableException("request-service is temporarily unavailable");
            }

            @Override
            public ResponseEntity<List<RequestResponseDto>> updateStatuses(Long eventId,
                                                                           RequestStatusUpdateDto update) {
                throw new ServiceUnavailableException("request-service is temporarily unavailable");
            }
        };
    }
}
