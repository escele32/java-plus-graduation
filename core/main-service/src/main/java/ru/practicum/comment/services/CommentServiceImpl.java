package ru.practicum.comment.services;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.comment.dto.CommentResponseDto;
import ru.practicum.comment.dto.NewCommentDto;
import ru.practicum.comment.dto.UpdateCommentDto;
import ru.practicum.comment.model.Comment;
import ru.practicum.comment.mapper.CommentMapper;
import ru.practicum.comment.model.CommentStatus;
import ru.practicum.comment.repository.CommentRepository;
import ru.practicum.event.enums.EventState;
import ru.practicum.event.model.Event;
import ru.practicum.event.repository.EventRepository;
import ru.practicum.exception.ConflictException;
import ru.practicum.exception.NotFoundException;
import ru.practicum.user.User;
import ru.practicum.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

import static java.lang.String.format;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommentServiceImpl implements CommentService {
    CommentRepository commentRepository;
    EventRepository eventRepository;
    UserRepository userRepository;

    @Override
    public List<CommentResponseDto> getPublishedCommentsForEventPublic(Long eventId, Integer from, Integer size) {
        validateEventExists(eventId);

        Page<Comment> comments = commentRepository.findByEventIdAndStatus(
                eventId,
                CommentStatus.PUBLISHED,
                PageRequest.of(from / size, size));

        return comments.getContent().stream()
                .map(CommentMapper::toResponseDto)
                .toList();
    }

    @Override
    public CommentResponseDto getPublishedCommentPublic(Long eventId, Long commentId) {
        validateEventExists(eventId);

        Comment comment = commentRepository.findByIdAndEventIdAndStatus(
                        commentId,
                        eventId,
                        CommentStatus.PUBLISHED)
                .orElseThrow(() -> new NotFoundException("Comment not found or not published"));

        return CommentMapper.toResponseDto(comment);
    }

    @Override
    @Transactional
    public CommentResponseDto createCommentPrivate(Long userId, Long eventId, NewCommentDto commentDto) {
        User user = getUserIfExists(userId);
        Event event = getEventIfExists(eventId);

        validateEventPublished(event);

        Comment comment = CommentMapper.toComment(commentDto);
        comment.setAuthor(user);
        comment.setEvent(event);

        Comment savedComment = commentRepository.save(comment);
        return CommentMapper.toResponseDto(savedComment);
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
        return CommentMapper.toResponseDto(updatedComment);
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

        return comments.getContent().stream()
                .map(CommentMapper::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public CommentResponseDto publishCommentAdmin(Long commentId) {
        Comment comment = getCommentIfExists(commentId);
        validateCommentStatus(comment);

        comment.setStatus(CommentStatus.PUBLISHED);
        return CommentMapper.toResponseDto(commentRepository.save(comment));
    }

    @Override
    @Transactional
    public CommentResponseDto rejectCommentAdmin(Long commentId) {
        Comment comment = getCommentIfExists(commentId);
        validateCommentStatus(comment);

        comment.setStatus(CommentStatus.CANCELED);
        return CommentMapper.toResponseDto(commentRepository.save(comment));
    }

    @Override
    @Transactional
    public void deleteCommentAdmin(Long commentId) {
        commentRepository.deleteById(commentId);
    }


    private User getUserIfExists(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(format("User not found: %d", userId)));
    }

    private Event getEventIfExists(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new NotFoundException(format("Event not found: %d", eventId)));
    }

    private Comment getCommentIfExists(Long commentId) {
        return commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException(format("Comment not found: %d", commentId)));
    }

    private void validateEventExists(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new NotFoundException(format("Event not found: %d", eventId));
        }
    }

    private void validateUserIsAuthor(Long userId, Comment comment) {
        if (!comment.getAuthor().getId().equals(userId)) {
            throw new ConflictException(format("User %d is not the author of comment %d", userId, comment.getId()));
        }
    }

    private void validateEventPublished(Event event) {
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
