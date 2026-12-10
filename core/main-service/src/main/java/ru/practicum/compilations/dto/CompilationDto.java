package ru.practicum.compilations.dto;

import ru.practicum.event.dto.EventShortDto;

import java.util.List;

public record CompilationDto(
        Long id,
        String title,
        Boolean pinned,
        List<EventShortDto> events
) {
}
