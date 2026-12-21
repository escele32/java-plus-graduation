package ru.practicum.event.services;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import ru.practicum.StatsClient;
import ru.practicum.ViewStatsDto;
import ru.practicum.category.entity.Category;
import ru.practicum.category.repository.CategoryRepository;
import ru.practicum.event.feign.RequestInternalClient;
import ru.practicum.event.feign.UserInternalClient;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.dto.UpdateEventAdminDto;
import ru.practicum.event.dto.UpdateEventDto;
import ru.practicum.event.enums.AdminStateAction;
import ru.practicum.event.enums.EventSort;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.mappers.EventMapper;
import ru.practicum.event.entity.Event;
import ru.practicum.event.model.EventRequestStatusUpdateRequest;
import ru.practicum.event.model.EventRequestStatusUpdateResult;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.request.enums.RequestStatus;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.request.dto.RequestStatusUpdateDto;
import ru.practicum.user.dto.UserResponseDto;
import ru.practicum.user.dto.UserShortResponseDto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.lang.String.format;
import static java.util.stream.Collectors.toList;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EventServiceImpl implements EventService {
    EventRepository eventRepository;
    CategoryRepository categoryRepository;
    EventMapper eventMapper;
    UserInternalClient userInternalClient;
    RequestInternalClient requestInternalClient;
    StatsClient statsClient;

    static int MIN_HOURS_BEFORE_EVENT = 2;
    static String APP_NAME = "ewm-main";
    static String PUBLIC_APP = "ewm-service";
    static DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    static LocalDateTime STATS_BEGIN =
            LocalDateTime.of(2000, 1, 1, 0, 0);

    @Override
    public EventFullDto createEvent(Long userId, NewEventDto dto) {

        UserResponseDto initiator = getUserOrNotFound(userId, "Пользователь с id %d не найден");

        Category category = categoryRepository.findById(dto.getCategory())
                .orElseThrow(() -> new NotFoundException(format("Категория с id %d не найдена", dto.getCategory())));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime minEventDate = now.plusHours(MIN_HOURS_BEFORE_EVENT);

        if (dto.getEventDate().isBefore(minEventDate)) {
            throw new ConflictException(format("Дата события должна быть не раньше, чем через %s часа от текущего момента. Текущее время: %s, минимальная дата: %s, переданная дата: %s", MIN_HOURS_BEFORE_EVENT, now, minEventDate, dto.getEventDate()));
        }

        Event event = eventMapper.toEntity(dto, category, initiator.getId());

        Event saved = eventRepository.save(event);

        return eventMapper.toFullDto(saved, initiator, 0L, 0L);
    }

    @Override
    @Transactional
    public List<EventShortDto> getEventsByUser(Long userId, Integer from, Integer size) {

        getUserOrNotFound(userId, "Пользователь с id %d не найден");

        Pageable pageable = PageRequest.of(from / size, size, Sort.by(Sort.Direction.DESC, "created"));

        Page<Event> page = eventRepository.findByInitiatorId(userId, pageable);

        if (page.isEmpty()) {
            return Collections.emptyList();
        }

        List<Event> content = page.getContent();
        List<Long> eventIds = content.stream()
                .map(Event::getId)
                .collect(toList());

        return mapToShortDtos(content,
                getViewsForEvents(eventIds),
                getConfirmedRequestsMap(eventIds));
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getEventByUser(Long userId, Long eventId) {

        UserResponseDto initiator = getUserOrNotFound(userId, "Пользователь с id %d не найден");

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Событие с id %d не найдено", eventId)));

        if (!event.getInitiatorId().equals(userId)) {
            throw new NotFoundException(format("Событие с id %d не принадлежит пользователю %d", eventId, userId));
        }

        Long views = getViews("/events/" + eventId);
        Long confirmedRequests = requestInternalClient.countConfirmedRequests(eventId).getBody();

        return eventMapper.toFullDto(event, initiator, confirmedRequests, views);
    }


    @Override
    @Transactional
    public EventFullDto updateEventByUser(Long userId, Long eventId, UpdateEventDto dto) {

        UserResponseDto initiator = getUserOrNotFound(userId, "Пользователь с id %d не найден");

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Событие с id %d не найдено", eventId)));

        if (!event.getInitiatorId().equals(userId)) {
            throw new NotFoundException(format("Событие с id %d не принадлежит пользователю %d", eventId, userId));
        }

        if (event.getState() != EventState.PENDING && event.getState() != EventState.CANCELED) {
            throw new ConflictException(format("Только события в статусе PENDING или CANCELED можно редактировать. Текущий статус: %s", event.getState()));
        }

        LocalDateTime now = LocalDateTime.now();
        if (dto.getEventDate() != null) {
            LocalDateTime minEventDate = now.plusHours(2);
            if (dto.getEventDate().isBefore(minEventDate)) {
                throw new ConflictException("Дата события должна быть не раньше, чем через 2 часа от текущего момента");
            }
        }

        updateEventFields(event, dto);

        Event updated = eventRepository.save(event);

        Long views = getViews("/events/" + eventId);
        Long confirmedRequests = requestInternalClient.countConfirmedRequests(eventId).getBody();

        return eventMapper.toFullDto(updated, initiator, confirmedRequests, views);
    }

    @Override
    @Transactional
    public EventFullDto updateEventByAdmin(Long eventId, UpdateEventAdminDto dto) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Событие с id %d не найдено", eventId)));

        if (dto.getStateAction() == AdminStateAction.PUBLISH_EVENT) {
            if (event.getState() != EventState.PENDING) {
                throw new ConflictException(format("Событие можно опубликовать только в статусе PENDING. Текущий статус: %s", event.getState()));
            }

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime minEventDate = now.plusHours(1);
            if (event.getEventDate().isBefore(minEventDate)) {
                throw new ConflictException(format("Дата события должна быть не раньше, чем через час от текущего момента. Текущее время: %s, дата события: %s", now, event.getEventDate()));
            }

            event.setState(EventState.PUBLISHED);
            event.setPublished(LocalDateTime.now());
        }

        if (dto.getStateAction() == AdminStateAction.REJECT_EVENT) {
            if (event.getState() == EventState.PUBLISHED) {
                throw new ConflictException(format("Нельзя отклонить уже опубликованное событие. Текущий статус: %s", event.getState()));
            }

            event.setState(EventState.CANCELED);
        }

        updateEventFields(event, dto);

        Event updated = eventRepository.save(event);

        UserResponseDto initiator = getUserOrNotFound(updated.getInitiatorId(), "Пользователь с id %d не найден");

        return eventMapper.toFullDto(updated, initiator, 0L, 0L);
    }

    @Override
    public List<EventFullDto> searchEventsAdmin(List<Long> users, List<EventState> states, List<Long> categories,
                                                LocalDateTime rangeStart, LocalDateTime rangeEnd, Integer from,
                                                Integer size) {

        if (rangeStart == null) {
            rangeStart = LocalDateTime.now().minusYears(100);
        }
        if (rangeEnd == null) {
            rangeEnd = LocalDateTime.now().plusYears(100);
        }

        Pageable pageable = PageRequest.of(from / size, size, Sort.by(Sort.Direction.DESC, "eventDate"));

        Page<Event> page = eventRepository.searchEventsAdmin(
                users,
                states != null ? states.stream().map(Enum::name).collect(toList()) : null,
                categories,
                rangeStart,
                rangeEnd,
                pageable
        );

        if (page.isEmpty()) {
            return Collections.emptyList();
        }

        List<Event> content = page.getContent();
        List<Long> eventIds = content.stream()
                .map(Event::getId)
                .collect(toList());

        Map<Long, Long> confirmedMap = getConfirmedRequestsMap(eventIds);
        Map<Long, Long> viewsMap = getViewsForEvents(eventIds);
        Map<Long, UserResponseDto> initiatorsMap = getUserFullMap(content);

        return content.stream()
                .map(event -> eventMapper.toFullDto(event,
                        initiatorsMap.get(event.getInitiatorId()),
                        confirmedMap.getOrDefault(event.getId(), 0L),
                        viewsMap.getOrDefault(event.getId(), 0L)))
                .collect(toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventShortDto> getPublicEvents(String text, List<Long> categories, Boolean paid,
                                               LocalDateTime rangeStart, LocalDateTime rangeEnd,
                                               Boolean onlyAvailable, EventSort sort, Integer from,
                                               Integer size, HttpServletRequest request) {

        if (rangeStart != null && rangeEnd != null && rangeStart.isAfter(rangeEnd)) {
            throw new IllegalArgumentException("rangeStart не может быть позже rangeEnd");
        }

        saveHit(request);

        if (rangeStart == null) {
            rangeStart = LocalDateTime.now();
        }
        if (rangeEnd == null) {
            rangeEnd = LocalDateTime.now().plusYears(100);
        }

        Sort sortBy = sort == EventSort.EVENT_DATE
                ? Sort.by(Sort.Direction.ASC, "eventDate")
                : Sort.by(Sort.Direction.DESC, "views");

        Pageable pageable = PageRequest.of(from / size, size, sortBy);

        Page<Event> page = eventRepository.findPublicEvents(text, categories, paid, rangeStart, rangeEnd,
                pageable
        );

        if (page.isEmpty()) {
            return Collections.emptyList();
        }

        List<Event> content = page.getContent();
        List<Long> eventIds = content.stream()
                .map(Event::getId)
                .collect(toList());

        // onlyAvailable больше не фильтр SQL: заявки хранятся в отдельной БД request-service,
        // поэтому сначала выбирается страница событий, затем фильтруются недоступные
        Map<Long, Long> confirmedMap = getConfirmedRequestsMap(eventIds);

        if (onlyAvailable) {
            content = content.stream()
                    .filter(event -> event.getParticipantLimit() == 0
                            || confirmedMap.getOrDefault(event.getId(), 0L) < event.getParticipantLimit())
                    .collect(toList());

            if (content.isEmpty()) {
                return Collections.emptyList();
            }
        }

        List<Long> availableIds = content.stream()
                .map(Event::getId)
                .collect(toList());

        return mapToShortDtos(content, getViewsForEvents(availableIds), confirmedMap);
    }

    @Override
    public void saveHit(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ip = request.getRemoteAddr();
        statsClient.saveHit(APP_NAME, uri, ip);
    }

    @Override
    @Transactional(readOnly = true)
    public EventFullDto getPublicEventById(Long id, HttpServletRequest request) {

        saveHit(request);

        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(format("Событие с id %d не найдено", id)));

        if (event.getState() != EventState.PUBLISHED) {
            throw new NotFoundException(format("Событие с id %d не опубликовано", id));
        }

        Long confirmedRequests = requestInternalClient.countConfirmedRequests(id).getBody();

        Long views = getViews("/events/" + id);

        UserResponseDto initiator = getUserOrNotFound(event.getInitiatorId(), "Пользователь с id %d не найден");

        return eventMapper.toFullDto(event, initiator, confirmedRequests, views);
    }

    @Override
    public List<EventShortDto> toShortDtos(List<Event> events) {
        if (events == null || events.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Long> views = loadViewsSafely(events);

        List<Long> eventIds = events.stream()
                .map(Event::getId)
                .collect(toList());

        return mapToShortDtos(events, views, getConfirmedRequestsMap(eventIds));
    }

    private List<EventShortDto> mapToShortDtos(List<Event> events, Map<Long, Long> viewsMap,
                                               Map<Long, Long> confirmedMap) {
        Map<Long, UserShortResponseDto> initiatorsMap = getUserShortMap(events);

        return events.stream()
                .map(event -> eventMapper.toShortDto(event,
                        initiatorsMap.get(event.getInitiatorId()),
                        confirmedMap.getOrDefault(event.getId(), 0L),
                        viewsMap.getOrDefault(event.getId(), 0L)))
                .collect(toList());
    }

    private Map<Long, Long> loadViews(List<Event> events) {
        if (events.isEmpty()) {
            return Map.of();
        }
        List<String> uris = events.stream()
                .map(event -> "/events/" + event.getId())
                .toList();
        List<ViewStatsDto> stats = statsClient.getStats(
                STATS_BEGIN.format(FORMATTER),
                LocalDateTime.now().plusSeconds(1).format(FORMATTER),
                uris,
                true
        );
        Map<Long, Long> result = new HashMap<>();
        for (ViewStatsDto stat : stats) {
            if (!PUBLIC_APP.equals(stat.getApp())) {
                continue;
            }

            String prefix = "/events/";
            if (stat.getUri() != null && stat.getUri().startsWith(prefix)) {
                try {
                    long eventId = Long.parseLong(stat.getUri().substring(prefix.length()));
                    result.put(eventId, stat.getHits());
                } catch (NumberFormatException ignored) {
                    // Statistics for unrelated URIs are ignored.
                }
            }
        }
        return result;
    }

    private Map<Long, Long> loadViewsSafely(List<Event> events) {
        try {
            return loadViews(events);
        } catch (RestClientException exception) {
            log.warn("Stats-server недоступен", exception);
            return Map.of();
        }
    }

    private UserResponseDto getUserOrNotFound(Long userId, String messageTemplate) {
        ResponseEntity<UserResponseDto> response = userInternalClient.getUser(userId);
        UserResponseDto user = response != null ? response.getBody() : null;
        if (user == null) {
            throw new NotFoundException(format(messageTemplate, userId));
        }
        return user;
    }

    private Map<Long, UserResponseDto> getUserFullMap(List<Event> events) {
        List<Long> userIds = events.stream()
                .map(Event::getInitiatorId)
                .distinct()
                .collect(toList());

        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        ResponseEntity<List<UserResponseDto>> response = userInternalClient.getUsers(userIds);
        List<UserResponseDto> users = response != null && response.getBody() != null
                ? response.getBody()
                : Collections.emptyList();

        Map<Long, UserResponseDto> result = new HashMap<>();
        for (UserResponseDto user : users) {
            result.put(user.getId(), user);
        }
        return result;
    }

    private Map<Long, UserShortResponseDto> getUserShortMap(List<Event> events) {
        Map<Long, UserResponseDto> users = getUserFullMap(events);
        Map<Long, UserShortResponseDto> result = new HashMap<>();
        for (UserResponseDto user : users.values()) {
            result.put(user.getId(), new UserShortResponseDto(user.getId(), user.getName()));
        }
        return result;
    }

    private Map<Long, Long> getConfirmedRequestsMap(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyMap();
        }

        ResponseEntity<Map<Long, Long>> response = requestInternalClient.countConfirmedByEventIds(eventIds);

        return response != null && response.getBody() != null
                ? response.getBody()
                : Collections.emptyMap();
    }

    private void updateEventFields(Event event, UpdateEventDto dto) {

        if (dto.getTitle() != null) {
            event.setTitle(dto.getTitle());
        }
        if (dto.getAnnotation() != null) {
            event.setAnnotation(dto.getAnnotation());
        }
        if (dto.getDescription() != null) {
            event.setDescription(dto.getDescription());
        }
        if (dto.getEventDate() != null) {
            event.setEventDate(dto.getEventDate());
        }
        if (dto.getPaid() != null) {
            event.setPaid(dto.getPaid());
        }
        if (dto.getParticipantLimit() != null) {
            event.setParticipantLimit(dto.getParticipantLimit());
        }
        if (dto.getRequestModeration() != null) {
            event.setRequestModeration(dto.getRequestModeration());
        }
        if (dto.getCategory() != null) {
            Category category = categoryRepository.findById(dto.getCategory())
                    .orElseThrow(() -> new NotFoundException(format("Категория с id %d не найдена", dto.getCategory())));
            event.setCategory(category);
        }
        if (dto.getLocation() != null) {
            event.setLocation(eventMapper.toLocation(dto.getLocation()));
        }

        if (dto.getStateAction() != null) {
            switch (dto.getStateAction()) {
                case SEND_TO_REVIEW:
                    event.setState(EventState.PENDING);
                    break;
                case CANCEL_REVIEW:
                    event.setState(EventState.CANCELED);
                    break;
            }
        }
    }

    private void updateEventFields(Event event, UpdateEventAdminDto dto) {
        if (dto.getTitle() != null) {
            event.setTitle(dto.getTitle());
        }
        if (dto.getAnnotation() != null) {
            event.setAnnotation(dto.getAnnotation());
        }
        if (dto.getDescription() != null) {
            event.setDescription(dto.getDescription());
        }
        if (dto.getEventDate() != null) {
            event.setEventDate(dto.getEventDate());
        }
        if (dto.getPaid() != null) {
            event.setPaid(dto.getPaid());
        }
        if (dto.getParticipantLimit() != null) {
            event.setParticipantLimit(dto.getParticipantLimit());
        }
        if (dto.getRequestModeration() != null) {
            event.setRequestModeration(dto.getRequestModeration());
        }
        if (dto.getCategory() != null) {
            Category category = categoryRepository.findById(dto.getCategory())
                    .orElseThrow(() -> new NotFoundException(format("Категория с id %d не найдена", dto.getCategory())));
            event.setCategory(category);
        }
        if (dto.getLocation() != null) {
            event.setLocation(eventMapper.toLocation(dto.getLocation()));
        }
    }

    private Long getViews(String uri) {
        LocalDateTime start = LocalDateTime.now().minusYears(100);
        LocalDateTime end = LocalDateTime.now();

        String startStr = start.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        String endStr = end.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        try {
            List<ViewStatsDto> stats = statsClient.getStats(startStr, endStr, List.of(uri), true);
            if (!stats.isEmpty()) {
                return stats.get(0).getHits();
            }
        } catch (Exception e) {
            throw new NotFoundException("Ошибка при получении статистики");
        }
        return 0L;
    }

    private Map<Long, Long> getViewsForEvents(List<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<String> uris = eventIds.stream()
                .map(id -> "/events/" + id)
                .collect(toList());

        LocalDateTime start = LocalDateTime.now().minusYears(100);
        LocalDateTime end = LocalDateTime.now();

        String startStr = start.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
        String endStr = end.format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));

        List<ViewStatsDto> stats = statsClient.getStats(startStr, endStr, uris, false);

        Map<Long, Long> viewsMap = new HashMap<>();

        for (ViewStatsDto stat : stats) {
            String uri = stat.getUri();
            Long eventId = Long.valueOf(uri.substring(uri.lastIndexOf('/') + 1));
            viewsMap.put(eventId, stat.getHits());
        }

        for (Long eventId : eventIds) {
            viewsMap.putIfAbsent(eventId, 0L);
        }

        return viewsMap;
    }

    @Override
    public List<RequestResponseDto> getRequestsByEventPrivate(Long userId, Long eventId) {
        getUserOrNotFound(userId, "User was not found %d");

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Event was not found: %d", eventId)));

        if (!event.getInitiatorId().equals(userId)) {
            throw new NotFoundException(format("User %d does not match the initiator %d", userId, event.getInitiatorId()));
        }

        ResponseEntity<List<RequestResponseDto>> response = requestInternalClient.getEventRequests(eventId);

        return response != null && response.getBody() != null
                ? response.getBody()
                : Collections.emptyList();
    }

    @Override
    @Transactional
    public EventRequestStatusUpdateResult updateRequestStatusesPrivate(
            Long userId, Long eventId,
            EventRequestStatusUpdateRequest updateRequest) {

        getUserOrNotFound(userId, "User was not found %d");

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Event was not found: %d", eventId)));

        if (!event.getInitiatorId().equals(userId)) {
            throw new NotFoundException(format("User %d does not match the initiator %d", userId, event.getInitiatorId()));
        }

        if (!event.getRequestModeration() || event.getParticipantLimit() == 0) {
            throw new ConflictException("Event does not require request moderation");
        }

        ResponseEntity<Long> countResponse = requestInternalClient.countConfirmedRequests(eventId);
        long confirmedRequestsCount = countResponse != null && countResponse.getBody() != null
                ? countResponse.getBody()
                : 0L;

        List<RequestResponseDto> requests;
        if (updateRequest.getRequestIds() == null || updateRequest.getRequestIds().isEmpty()) {
            requests = Collections.emptyList();
        } else {
            ResponseEntity<List<RequestResponseDto>> response =
                    requestInternalClient.getRequestsByIds(eventId, updateRequest.getRequestIds());
            requests = response != null && response.getBody() != null
                    ? response.getBody()
                    : Collections.emptyList();
        }

        boolean hasNonPending = requests.stream()
                .anyMatch(request -> !RequestStatus.PENDING.name().equals(request.getStatus()));

        if (hasNonPending) {
            throw new ConflictException("All requests must have PENDING status");
        }

        if (updateRequest.getStatus() == RequestStatus.CONFIRMED) {
            long limit = event.getParticipantLimit();
            if (limit > 0 && confirmedRequestsCount + requests.size() > limit) {
                throw new ConflictException("Participant limit exceeded");
            }
        }

        List<RequestResponseDto> updated;
        if (requests.isEmpty()) {
            updated = Collections.emptyList();
        } else {
            List<Long> requestIds = requests.stream()
                    .map(RequestResponseDto::getId)
                    .collect(toList());

            ResponseEntity<List<RequestResponseDto>> response = requestInternalClient.updateStatuses(
                    eventId, new RequestStatusUpdateDto(requestIds, updateRequest.getStatus()));

            updated = response != null && response.getBody() != null
                    ? response.getBody()
                    : Collections.emptyList();
        }

        if (updateRequest.getStatus() == RequestStatus.CONFIRMED) {
            return new EventRequestStatusUpdateResult(updated, Collections.emptyList());
        }
        return new EventRequestStatusUpdateResult(Collections.emptyList(), updated);
    }
}
