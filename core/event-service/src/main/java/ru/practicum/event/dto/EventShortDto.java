package ru.practicum.event.dto;

import lombok.*;
import lombok.experimental.FieldDefaults;
import ru.practicum.category.dto.CategoryResponseDto;
import ru.practicum.user.dto.UserShortResponseDto;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EventShortDto {
    Long id;
    String annotation;
    String title;
    LocalDateTime eventDate;
    Boolean paid;
    CategoryResponseDto category;
    UserShortResponseDto initiator;
    Long views;
    Long confirmedRequests;
}
