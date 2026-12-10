package ru.practicum.event.controllers;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventDto;
import ru.practicum.event.model.EventRequestStatusUpdateRequest;
import ru.practicum.event.model.EventRequestStatusUpdateResult;
import ru.practicum.event.services.EventService;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.util.ApiPath;

import java.util.List;

@RestController
@RequestMapping(ApiPath.USERS + ApiPath.US_ID + ApiPath.EVENTS)
@Validated
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventUserController {
    EventService eventService;

    @PostMapping
    public ResponseEntity<EventFullDto> createEvent(
            @PathVariable Long userId,
            @Valid @RequestBody NewEventDto dto) {

        EventFullDto created = eventService.createEvent(userId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<EventShortDto>> getEventsByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size) {

        List<EventShortDto> events = eventService.getEventsByUser(userId, from, size);
        return ResponseEntity.ok(events);
    }

    @GetMapping(ApiPath.EV_ID)
    public ResponseEntity<EventFullDto> getEventByUser(
            @PathVariable Long userId,
            @PathVariable Long eventId) {

        EventFullDto event = eventService.getEventByUser(userId, eventId);
        return ResponseEntity.ok(event);
    }

    @PatchMapping(ApiPath.EV_ID)
    public ResponseEntity<EventFullDto> updateEventByUser(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @Valid @RequestBody UpdateEventDto dto) {

        EventFullDto event = eventService.updateEventByUser(userId, eventId, dto);
        return ResponseEntity.ok(event);
    }

    @GetMapping(ApiPath.EV_ID + ApiPath.REQUESTS)
    public List<RequestResponseDto> getRequestsByEvent(
            @PathVariable Long userId,
            @PathVariable Long eventId) {
        return eventService.getRequestsByEventPrivate(userId, eventId);
    }

    @PatchMapping(ApiPath.EV_ID + ApiPath.REQUESTS)
    public EventRequestStatusUpdateResult updateRequestStatuses(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @Valid @RequestBody EventRequestStatusUpdateRequest updateRequest) {
        return eventService.updateRequestStatusesPrivate(userId, eventId, updateRequest);
    }
}
