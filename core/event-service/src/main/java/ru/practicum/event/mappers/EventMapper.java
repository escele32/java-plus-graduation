package ru.practicum.event.mappers;

import org.springframework.stereotype.Component;
import ru.practicum.category.entity.Category;
import ru.practicum.category.mapper.CategoryMapper;
import ru.practicum.event.dto.EventFullDto;
import ru.practicum.event.dto.EventShortDto;
import ru.practicum.event.dto.LocationDto;
import ru.practicum.event.dto.NewEventDto;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.entity.Event;
import ru.practicum.event.entity.Location;
import ru.practicum.user.dto.UserResponseDto;
import ru.practicum.user.dto.UserShortResponseDto;

import java.time.LocalDateTime;

@Component
public class EventMapper {

    public Event toEntity(NewEventDto dto, Category category, Long initiatorId) {
        if (dto == null) {
            return null;
        }

        Event event = new Event();
        event.setTitle(dto.getTitle());
        event.setAnnotation(dto.getAnnotation());
        event.setDescription(dto.getDescription());
        event.setEventDate(dto.getEventDate());
        event.setPaid(dto.getPaid() != null ? dto.getPaid() : false);
        event.setParticipantLimit(dto.getParticipantLimit() != null ? dto.getParticipantLimit() : 0);
        event.setRequestModeration(dto.getRequestModeration() != null ? dto.getRequestModeration() : true);
        event.setCategory(category);
        // Пользователь хранится в user-service: в событии остаётся только его id
        event.setInitiatorId(initiatorId);
        event.setCreated(LocalDateTime.now());
        event.setState(EventState.PENDING);

        if (dto.getLocation() != null) {
            event.setLocation(toLocation(dto.getLocation()));
        }

        return event;
    }

    public EventShortDto toShortDto(Event event, UserShortResponseDto initiator,
                                    Long confirmedRequests, Long views) {
        if (event == null) {
            return null;
        }

        return new EventShortDto(
                event.getId(),
                event.getAnnotation(),
                event.getTitle(),
                event.getEventDate(),
                event.getPaid(),
                CategoryMapper.toCategoryDto(event.getCategory()),
                initiator,
                confirmedRequests != null ? confirmedRequests : 0L,
                views != null ? views : 0L
        );
    }

    public EventFullDto toFullDto(Event event, UserResponseDto initiator,
                                  Long confirmedRequests, Long views) {
        if (event == null) {
            return null;
        }

        return new EventFullDto(
                event.getId(),
                event.getAnnotation(),
                event.getDescription(),
                event.getTitle(),
                event.getEventDate(),
                event.getCreated(),
                event.getPublished(),
                event.getPaid(),
                event.getParticipantLimit(),
                event.getRequestModeration(),
                event.getState() != null ? event.getState().name() : null,
                CategoryMapper.toCategoryDto(event.getCategory()),
                initiator,
                toLocationDto(event.getLocation()),
                confirmedRequests,
                views
        );
    }

    public Location toLocation(LocationDto dto) {
        if (dto == null) {
            return null;
        }

        Location location = new Location();
        location.setLat(dto.getLat());
        location.setLon(dto.getLon());
        return location;
    }

    public LocationDto toLocationDto(Location location) {
        if (location == null) {
            return null;
        }

        return new LocationDto(
                location.getLat(),
                location.getLon()
        );
    }
}
