package ru.practicum.comment.controllers;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.comment.dto.CommentResponseDto;
import ru.practicum.comment.services.CommentService;
import ru.practicum.util.ApiPath;

import java.util.List;

@RestController
@RequestMapping(ApiPath.EVENTS + ApiPath.EV_ID + ApiPath.COMMENTS)
@RequiredArgsConstructor
@Slf4j
@Validated
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommentControllerPublic {
    CommentService commentService;

    @GetMapping
    public List<CommentResponseDto> getEventComments(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") @PositiveOrZero Integer from,
            @RequestParam(defaultValue = "10") @Positive Integer size) {
        log.info("Get comments on event {}", eventId);
        return commentService.getPublishedCommentsForEventPublic(eventId, from, size);
    }

    @GetMapping(ApiPath.COM_ID)
    public CommentResponseDto getComment(
            @PathVariable Long eventId,
            @PathVariable Long commentId) {
        log.info("Get comment with id {} on event {}", commentId, eventId);
        return commentService.getPublishedCommentPublic(eventId, commentId);
    }

}
