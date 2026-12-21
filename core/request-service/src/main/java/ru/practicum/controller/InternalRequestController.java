package ru.practicum.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.entity.Request;
import ru.practicum.mapper.RequestMapper;
import ru.practicum.repository.RequestRepository;
import ru.practicum.request.client.RequestInternalApi;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.request.dto.RequestStatusUpdateDto;
import ru.practicum.request.enums.RequestStatus;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InternalRequestController implements RequestInternalApi {
    RequestRepository requestRepository;

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<Map<Long, Long>> countConfirmedByEventIds(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyMap());
        }

        Map<Long, Long> counts = new HashMap<>();
        List<Object[]> rows = requestRepository.countByEventIdInAndStatus(eventIds, RequestStatus.CONFIRMED);
        for (Object[] row : rows) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return ResponseEntity.ok(counts);
    }

    @Override
    public ResponseEntity<Long> countConfirmedRequests(Long eventId) {
        return ResponseEntity.ok(requestRepository.countByEventIdAndStatus(eventId, RequestStatus.CONFIRMED));
    }

    @Override
    public ResponseEntity<List<RequestResponseDto>> getEventRequests(Long eventId) {
        return ResponseEntity.ok(requestRepository.findAllByEventId(eventId).stream()
                .map(RequestMapper::toResponseDto)
                .toList());
    }

    @Override
    public ResponseEntity<List<RequestResponseDto>> getRequestsByIds(Long eventId, List<Long> requestIds) {
        if (requestIds == null || requestIds.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(requestRepository.findAllByIdInAndEventId(requestIds, eventId).stream()
                .map(RequestMapper::toResponseDto)
                .toList());
    }

    @Override
    @Transactional
    public ResponseEntity<List<RequestResponseDto>> updateStatuses(Long eventId, RequestStatusUpdateDto update) {
        if (update == null || update.getRequestIds() == null || update.getRequestIds().isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        List<Request> requests = requestRepository.findAllByIdInAndEventId(update.getRequestIds(), eventId);
        requests.forEach(request -> request.setStatus(update.getStatus()));
        requestRepository.saveAll(requests);

        return ResponseEntity.ok(requests.stream()
                .map(RequestMapper::toResponseDto)
                .toList());
    }
}
