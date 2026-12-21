package ru.practicum.request.client;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.request.dto.RequestStatusUpdateDto;

import java.util.List;
import java.util.Map;

/**
 * Внутреннее API сервиса заявок для сервиса событий.
 * Реализация: request-service (InternalRequestController).
 * Батч-метод countConfirmedByEventIds позволяет проверить страницу событий одним вызовом.
 */
public interface RequestInternalApi {

    @GetMapping("/internal/requests/count-confirmed")
    ResponseEntity<Map<Long, Long>> countConfirmedByEventIds(
            @RequestParam(value = "ids", required = false) List<Long> eventIds);

    @GetMapping("/internal/events/{eventId}/requests/count-confirmed")
    ResponseEntity<Long> countConfirmedRequests(@PathVariable Long eventId);

    @GetMapping("/internal/events/{eventId}/requests")
    ResponseEntity<List<RequestResponseDto>> getEventRequests(@PathVariable Long eventId);

    @GetMapping("/internal/events/{eventId}/requests/by-ids")
    ResponseEntity<List<RequestResponseDto>> getRequestsByIds(@PathVariable Long eventId,
                                                              @RequestParam(value = "ids", required = false) List<Long> requestIds);

    @PatchMapping("/internal/events/{eventId}/requests/status")
    ResponseEntity<List<RequestResponseDto>> updateStatuses(@PathVariable Long eventId,
                                                            @RequestBody RequestStatusUpdateDto update);
}
