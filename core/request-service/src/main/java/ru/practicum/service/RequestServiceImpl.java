package ru.practicum.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.entity.Request;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.feign.EventInternalClient;
import ru.practicum.feign.UserInternalClient;
import ru.practicum.mapper.RequestMapper;
import ru.practicum.repository.RequestRepository;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.event.dto.EventInternalDto;
import ru.practicum.event.enums.EventState;
import ru.practicum.request.enums.RequestStatus;
import ru.practicum.user.dto.UserResponseDto;

import java.time.LocalDateTime;
import java.util.List;

import static java.lang.String.format;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RequestServiceImpl implements RequestService {
    RequestRepository requestRepository;
    UserInternalClient userInternalClient;
    EventInternalClient eventInternalClient;

    @Override
    @Transactional
    public RequestResponseDto addRequestPrivate(Long userId, Long eventId) {
        UserResponseDto requester = getUserOrNotFound(userId);

        EventInternalDto event = getEventOrNotFound(eventId);

        validateRequestCreation(requester, event);

        Request request = buildRequest(requester.getId(), event);
        Request savedRequest = requestRepository.save(request);

        return RequestMapper.toResponseDto(savedRequest);
    }

    @Override
    public List<RequestResponseDto> getUserRequestsPrivate(Long userId) {
        getUserOrNotFound(userId);

        List<Request> requests = requestRepository.findAllByRequesterId(userId);

        return requests.stream()
                .map(RequestMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public RequestResponseDto cancelRequestPrivate(Long userId, Long requestId) {
        Request request = requestRepository.findByIdAndRequesterId(requestId, userId)
                .orElseThrow(() -> new NotFoundException(format("Request with id %d for user %d was not found", requestId, userId)));

        if (request.getStatus() == RequestStatus.CANCELED) {
            throw new ConflictException("Request already canceled");
        }

        if (request.getStatus() == RequestStatus.CONFIRMED) {
            throw new ConflictException("Cannot cancel confirmed request");
        }

        request.setStatus(RequestStatus.CANCELED);
        Request updatedRequest = requestRepository.save(request);

        return RequestMapper.toResponseDto(updatedRequest);
    }

    private UserResponseDto getUserOrNotFound(Long userId) {
        ResponseEntity<UserResponseDto> response = userInternalClient.getUser(userId);
        UserResponseDto user = response != null ? response.getBody() : null;
        if (user == null) {
            throw new NotFoundException(format("User was not found: %d", userId));
        }
        return user;
    }

    private EventInternalDto getEventOrNotFound(Long eventId) {
        ResponseEntity<EventInternalDto> response = eventInternalClient.getEvent(eventId);
        EventInternalDto event = response != null ? response.getBody() : null;
        if (event == null) {
            throw new NotFoundException(format("Event was not found: %d", eventId));
        }
        return event;
    }

    private void validateRequestCreation(UserResponseDto requester, EventInternalDto event) {
        if (event.getInitiatorId().equals(requester.getId())) {
            throw new ConflictException("Initiator can't create request for own event");
        }

        if (event.getState() != EventState.PUBLISHED) {
            throw new ConflictException("Can't participate in unpublished event");
        }

        if (requestRepository.existsByEventIdAndRequesterId(event.getId(), requester.getId())) {
            throw new ConflictException("Request already exists");
        }

        if (event.getParticipantLimit() != 0 &&
                event.getParticipantLimit() <= requestRepository.countByEventIdAndStatus(event.getId(),
                        RequestStatus.CONFIRMED)) {
            throw new ConflictException("Participant limit reached");
        }
    }

    private Request buildRequest(Long requesterId, EventInternalDto event) {
        RequestStatus status = event.getRequestModeration() && event.getParticipantLimit() != 0
                ? RequestStatus.PENDING
                : RequestStatus.CONFIRMED;

        return Request.builder()
                .eventId(event.getId())
                .requesterId(requesterId)
                .created(LocalDateTime.now())
                .status(status)
                .build();
    }
}
