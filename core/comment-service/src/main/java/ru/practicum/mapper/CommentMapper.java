package ru.practicum.mapper;

import lombok.experimental.UtilityClass;
import ru.practicum.entity.Comment;
import ru.practicum.dto.CommentResponseDto;
import ru.practicum.dto.NewCommentDto;
import ru.practicum.entity.CommentStatus;
import ru.practicum.user.dto.UserShortResponseDto;

import java.time.LocalDateTime;

@UtilityClass
public class CommentMapper {
    public Comment toComment(NewCommentDto dto) {
        return Comment.builder()
                .text(dto.getText())
                .created(LocalDateTime.now())
                .status(CommentStatus.PENDING)
                .build();
    }

    public CommentResponseDto toResponseDto(Comment comment, UserShortResponseDto author) {
        return CommentResponseDto.builder()
                .id(comment.getId())
                .text(comment.getText())
                .author(author)
                .created(comment.getCreated())
                .updated(comment.getUpdated())
                .status(comment.getStatus().name())
                .eventId(comment.getEventId())
                .build();
    }
}
