package ru.practicum.event.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.UpdateEventAdminDto;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.services.EventService;
import ru.practicum.util.ApiPath;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(ApiPath.ADMIN + ApiPath.EVENTS)
@Validated
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventAdminController {
    EventService eventService;

    @GetMapping
    public ResponseEntity<List<EventFullDto>> searchEvents(
            @RequestParam(required = false) List<Long> users,
            @RequestParam(required = false) List<EventState> states,
            @RequestParam(required = false) List<Long> categories,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeEnd,
            @RequestParam(defaultValue = "0") @PositiveOrZero Integer from,
            @RequestParam(defaultValue = "10") @Positive Integer size) {

        List<EventFullDto> events = eventService.searchEventsAdmin(users, states, categories, rangeStart, rangeEnd,
                from, size);
        return ResponseEntity.ok(events);
    }

    @PatchMapping(ApiPath.EV_ID)
    public ResponseEntity<EventFullDto> updateEventByAdmin(
            @PathVariable Long eventId,
            @Valid @RequestBody UpdateEventAdminDto dto) {

        EventFullDto event = eventService.updateEventByAdmin(eventId, dto);
        return ResponseEntity.ok(event);
    }
}
