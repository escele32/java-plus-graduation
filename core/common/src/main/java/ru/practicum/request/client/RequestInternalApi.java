package ru.practicum.request.client;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.request.dto.RequestStatusUpdateDto;
import ru.practicum.util.ApiPath;

import java.util.List;
import java.util.Map;

/**
 * Внутреннее API сервиса заявок для сервиса событий.
 * Реализация: request-service (InternalRequestController).
 * Батч-метод countConfirmedByEventIds позволяет проверить страницу событий одним вызовом.
 */
public interface RequestInternalApi {

    @GetMapping(ApiPath.INTERNAL + ApiPath.REQUESTS + ApiPath.COUNT_CONFIRMED)
    ResponseEntity<Map<Long, Long>> countConfirmedByEventIds(
            @RequestParam(value = "ids", required = false) List<Long> eventIds);

    @GetMapping(ApiPath.INTERNAL + ApiPath.EVENTS + ApiPath.EV_ID + ApiPath.REQUESTS + ApiPath.COUNT_CONFIRMED)
    ResponseEntity<Long> countConfirmedRequests(@PathVariable Long eventId);

    @GetMapping(ApiPath.INTERNAL + ApiPath.EVENTS + ApiPath.EV_ID + ApiPath.REQUESTS)
    ResponseEntity<List<RequestResponseDto>> getEventRequests(@PathVariable Long eventId);

    @GetMapping(ApiPath.INTERNAL + ApiPath.EVENTS + ApiPath.EV_ID + ApiPath.REQUESTS + ApiPath.BY_IDS)
    ResponseEntity<List<RequestResponseDto>> getRequestsByIds(@PathVariable Long eventId,
                                                              @RequestParam(value = "ids", required = false) List<Long> requestIds);

    @PatchMapping(ApiPath.INTERNAL + ApiPath.EVENTS + ApiPath.EV_ID + ApiPath.REQUESTS + ApiPath.STATUS)
    ResponseEntity<List<RequestResponseDto>> updateStatuses(@PathVariable Long eventId,
                                                            @RequestBody RequestStatusUpdateDto update);
}
