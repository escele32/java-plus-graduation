package ru.practicum.comment.controllers;

import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.comment.dto.CommentResponseDto;
import ru.practicum.comment.dto.NewCommentDto;
import ru.practicum.comment.dto.UpdateCommentDto;
import ru.practicum.comment.services.CommentService;
import ru.practicum.util.ApiPath;

@RestController
@RequestMapping(ApiPath.USERS + ApiPath.US_ID + ApiPath.COMMENTS)
@RequiredArgsConstructor
@Slf4j
@Validated
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommentControllerPrivate {
    CommentService commentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponseDto createComment(
            @PathVariable Long userId,
            @RequestParam Long eventId,
            @Valid @RequestBody NewCommentDto commentDto) {
        log.info("Create comment by user {} on event {}", userId, eventId);
        return commentService.createCommentPrivate(userId, eventId, commentDto);
    }

    @PatchMapping(ApiPath.COM_ID)
    public CommentResponseDto updateComment(
            @PathVariable Long userId,
            @PathVariable Long commentId,
            @Valid @RequestBody UpdateCommentDto commentDto) {
        log.info("Update comment {} by user {}", commentId, userId);
        return commentService.updateCommentPrivate(userId, commentId, commentDto);
    }

    @DeleteMapping(ApiPath.COM_ID)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @PathVariable Long userId,
            @PathVariable Long commentId) {
        log.info("Delete comment {} by user {}", commentId, userId);
        commentService.deleteCommentPrivate(userId, commentId);
    }

}
