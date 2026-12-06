package ru.practicum.event.services;

import jakarta.servlet.http.HttpServletRequest;
import ru.practicum.event.dto.*;
import ru.practicum.ewm.event.dto.*;
import ru.practicum.event.enums.EventSort;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.model.Event;
import ru.practicum.event.model.EventRequestStatusUpdateRequest;
import ru.practicum.event.model.EventRequestStatusUpdateResult;
import ru.practicum.request.dto.RequestResponseDto;

import java.time.LocalDateTime;
import java.util.List;

public interface EventService {

    List<EventShortDto> toShortDtos(List<Event> events);

    EventFullDto createEvent(Long userId, NewEventDto dto);

    List<EventShortDto> getEventsByUser(Long userId, Integer from, Integer size);

    EventFullDto getEventByUser(Long userId, Long eventId);

    EventFullDto updateEventByUser(Long userId, Long eventId, UpdateEventDto dto);

    List<EventFullDto> searchEventsAdmin(List<Long> users, List<EventState> states, List<Long> categories,
                                         LocalDateTime rangeStart, LocalDateTime rangeEnd, Integer from, Integer size
    );

    EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminDto dto);

    List<EventShortDto> getPublicEvents(String text, List<Long> categories, Boolean paid, LocalDateTime rangeStart,
                                        LocalDateTime rangeEnd, Boolean onlyAvailable, EventSort sort, Integer from,
                                        Integer size, HttpServletRequest request
    );

    void saveHit(HttpServletRequest request);

    EventFullDto getPublicEventById(Long id, HttpServletRequest request);

    EventRequestStatusUpdateResult updateRequestStatusesPrivate(Long userId, Long eventId,
                                                                EventRequestStatusUpdateRequest updateRequest);

    List<RequestResponseDto> getRequestsByEventPrivate(Long userId, Long eventId);
}
