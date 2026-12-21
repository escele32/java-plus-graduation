package ru.practicum.service;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.dto.CommentResponseDto;
import ru.practicum.dto.NewCommentDto;
import ru.practicum.dto.UpdateCommentDto;
import ru.practicum.mapper.CommentMapper;
import ru.practicum.entity.Comment;
import ru.practicum.entity.CommentStatus;
import ru.practicum.repository.CommentRepository;
import ru.practicum.feign.EventInternalClient;
import ru.practicum.feign.UserInternalClient;
import ru.practicum.event.dto.EventInternalDto;
import ru.practicum.event.enums.EventState;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.user.dto.UserResponseDto;
import ru.practicum.user.dto.UserShortResponseDto;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.lang.String.format;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommentServiceImpl implements CommentService {
    CommentRepository commentRepository;
    UserInternalClient userInternalClient;
    EventInternalClient eventInternalClient;

    @Override
    public List<CommentResponseDto> getPublishedCommentsForEventPublic(Long eventId, Integer from, Integer size) {
        validateEventExists(eventId);

        Page<Comment> comments = commentRepository.findByEventIdAndStatus(
                eventId,
                CommentStatus.PUBLISHED,
                PageRequest.of(from / size, size));

        return toResponseDtos(comments.getContent());
    }

    @Override
    public CommentResponseDto getPublishedCommentPublic(Long eventId, Long commentId) {
        validateEventExists(eventId);

        Comment comment = commentRepository.findByIdAndEventIdAndStatus(
                        commentId,
                        eventId,
                        CommentStatus.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Comment not found or not published"));

        return CommentMapper.toResponseDto(comment, getAuthor(comment.getAuthorId()));
    }

    @Override
    @Transactional
    public CommentResponseDto createCommentPrivate(Long userId, Long eventId, NewCommentDto commentDto) {
        UserResponseDto author = getUserIfExists(userId);
        EventInternalDto event = getEventIfExists(eventId);

        validateEventPublished(event);

        Comment comment = CommentMapper.toComment(commentDto);
        comment.setAuthorId(author.getId());
        comment.setEventId(event.getId());

        Comment savedComment = commentRepository.save(comment);
        return CommentMapper.toResponseDto(savedComment, toShort(author));
    }


    @Override
    @Transactional
    public CommentResponseDto updateCommentPrivate(Long userId, Long commentId, UpdateCommentDto commentDto) {
        Comment comment = getCommentIfExists(commentId);
        validateUserIsAuthor(userId, comment);
        validateCommentNotRejected(comment);

        if (comment.getStatus() == CommentStatus.PUBLISHED) {
            comment.setStatus(CommentStatus.EDITED);
        }

        comment.setText(commentDto.getText());
        comment.setUpdated(LocalDateTime.now());

        Comment updatedComment = commentRepository.save(comment);
        return CommentMapper.toResponseDto(updatedComment, getAuthor(comment.getAuthorId()));
    }

    @Override
    @Transactional
    public void deleteCommentPrivate(Long userId, Long commentId) {
        Comment comment = getCommentIfExists(commentId);
        validateUserIsAuthor(userId, comment);
        commentRepository.delete(comment);
    }

    @Override
    public List<CommentResponseDto> searchCommentsAdmin(
            List<Long> users, List<String> statuses, List<Long> events, Integer from, Integer size) {

        List<CommentStatus> statusEnums = statuses != null ?
                statuses.stream()
                        .map(String::toUpperCase)
                        .map(CommentStatus::valueOf)
                        .toList() : null;

        Page<Comment> comments = commentRepository.searchComments(
                users,
                statusEnums,
                events,
                PageRequest.of(from / size, size));

        return toResponseDtos(comments.getContent());
    }

    @Override
    @Transactional
    public CommentResponseDto publishCommentAdmin(Long commentId) {
        Comment comment = getCommentIfExists(commentId);
        validateCommentStatus(comment);

        comment.setStatus(CommentStatus.PUBLISHED);
        return CommentMapper.toResponseDto(commentRepository.save(comment), getAuthor(comment.getAuthorId()));
    }

    @Override
    @Transactional
    public CommentResponseDto rejectCommentAdmin(Long commentId) {
        Comment comment = getCommentIfExists(commentId);
        validateCommentStatus(comment);

        comment.setStatus(CommentStatus.CANCELED);
        return CommentMapper.toResponseDto(commentRepository.save(comment), getAuthor(comment.getAuthorId()));
    }

    @Override
    @Transactional
    public void deleteCommentAdmin(Long commentId) {
        commentRepository.deleteById(commentId);
    }

    private List<CommentResponseDto> toResponseDtos(List<Comment> comments) {
        if (comments.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> authorIds = comments.stream()
                .map(Comment::getAuthorId)
                .distinct()
                .toList();

        Map<Long, UserShortResponseDto> authorsMap = getAuthorsMap(authorIds);

        return comments.stream()
                .map(comment -> CommentMapper.toResponseDto(comment, authorsMap.get(comment.getAuthorId())))
                .toList();
    }

    private UserResponseDto getUserIfExists(Long userId) {
        ResponseEntity<UserResponseDto> response = userInternalClient.getUser(userId);
        UserResponseDto user = response != null ? response.getBody() : null;
        if (user == null) {
            throw new NotFoundException(format("User not found: %d", userId));
        }
        return user;
    }

    private EventInternalDto getEventIfExists(Long eventId) {
        ResponseEntity<EventInternalDto> response = eventInternalClient.getEvent(eventId);
        EventInternalDto event = response != null ? response.getBody() : null;
        if (event == null) {
            throw new NotFoundException(format("Event not found: %d", eventId));
        }
        return event;
    }

    private void validateEventExists(Long eventId) {
        getEventIfExists(eventId);
    }

    private Comment getCommentIfExists(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException(format("Comment not found: %d", commentId)));
    }

    private UserShortResponseDto getAuthor(Long userId) {
        return toShort(getUserIfExists(userId));
    }

    private UserShortResponseDto toShort(UserResponseDto user) {
        return new UserShortResponseDto(user.getId(), user.getName());
    }

    private Map<Long, UserShortResponseDto> getAuthorsMap(List<Long> authorIds) {
        if (authorIds == null || authorIds.isEmpty()) {
            return Collections.emptyMap();
        }

        ResponseEntity<List<UserResponseDto>> response = userInternalClient.getUsers(authorIds);
        List<UserResponseDto> users = response != null && response.getBody() != null
                ? response.getBody()
                : Collections.emptyList();

        Map<Long, UserShortResponseDto> result = new HashMap<>();
        for (UserResponseDto user : users) {
            result.put(user.getId(), toShort(user));
        }
        return result;
    }

    private void validateUserIsAuthor(Long userId, Comment comment) {
        if (!comment.getAuthorId().equals(userId)) {
            throw new ConflictException(format("User %d is not the author of comment %d", userId, comment.getId()));
        }
    }

    private void validateEventPublished(EventInternalDto event) {
        if (event.getState() != EventState.PUBLISHED) {
            throw new ConflictException("Cannot comment on unpublished event");
        }
    }

    private void validateCommentNotRejected(Comment comment) {
        if (comment.getStatus() == CommentStatus.CANCELED) {
            throw new ConflictException("Cannot modify rejected comment");
        }
    }

    private void validateCommentStatus(Comment comment) {
        if (comment.getStatus() != CommentStatus.PENDING) {
            throw new ConflictException("Only pending comments can be published or rejected");
        }
    }
}
