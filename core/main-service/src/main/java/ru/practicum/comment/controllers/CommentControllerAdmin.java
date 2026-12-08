package ru.practicum.comment.controllers;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.practicum.comment.dto.CommentResponseDto;
import ru.practicum.comment.services.CommentService;
import ru.practicum.util.ApiPath;

import java.util.List;

@RestController
@RequestMapping(ApiPath.ADMIN + ApiPath.COMMENTS)
@RequiredArgsConstructor
@Slf4j
@Validated
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CommentControllerAdmin {
    CommentService commentService;

    @GetMapping
    public List<CommentResponseDto> searchComments(
            @RequestParam(required = false) List<Long> users,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) List<Long> events,
            @RequestParam(defaultValue = "0") @PositiveOrZero Integer from,
            @RequestParam(defaultValue = "10") @Positive Integer size) {
        log.info("Search comments with filters: {}, {}, {}", users, statuses, events);
        return commentService.searchCommentsAdmin(users, statuses, events, from, size);
    }

    @PatchMapping(ApiPath.COM_ID + ApiPath.PUBLISH)
    public CommentResponseDto publishComment(
            @PathVariable Long commentId) {
        log.info("Publish comment {}", commentId);
        return commentService.publishCommentAdmin(commentId);
    }

    @PatchMapping(ApiPath.COM_ID + ApiPath.REJECT)
    public CommentResponseDto rejectComment(
            @PathVariable Long commentId) {
        log.info("Reject comment {}", commentId);
        return commentService.rejectCommentAdmin(commentId);
    }

    @DeleteMapping(ApiPath.COMMENTS)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCommentByAdmin(
            @PathVariable Long commentId) {
        log.info("Delete comment {} by admin", commentId);
        commentService.deleteCommentAdmin(commentId);
    }
}
