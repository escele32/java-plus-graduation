package ru.practicum.request;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.model.Event;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.request.dto.RequestResponseDto;
import ru.practicum.user.User;
import ru.practicum.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static java.lang.String.format;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RequestServiceImpl implements RequestService {
    RequestRepository requestRepository;
    EventRepository eventRepository;
    UserRepository userRepository;

    @Override
    @Transactional
    public RequestResponseDto addRequestPrivate(Long userId, Long eventId) {
        User requester = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(format("User was not found: %d", userId)));

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Event was not found: %d", eventId)));

        validateRequestCreation(requester, event);

        Request request = buildRequest(requester, event);
        Request savedRequest = requestRepository.save(request);

        return RequestMapper.toResponseDto(savedRequest);
    }

    @Override
    public List<RequestResponseDto> getUserRequestsPrivate(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException(format("User was not found: %d", userId));
        }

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

    private void validateRequestCreation(User requester, Event event) {
        if (event.getInitiator().getId().equals(requester.getId())) {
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

    private Request buildRequest(User requester, Event event) {
        RequestStatus status = event.getRequestModeration() && event.getParticipantLimit() != 0
                ? RequestStatus.PENDING
                : RequestStatus.CONFIRMED;

        return Request.builder()
                .event(event)
                .requester(requester)
                .created(LocalDateTime.now())
                .status(status)
                .build();
    }
}
