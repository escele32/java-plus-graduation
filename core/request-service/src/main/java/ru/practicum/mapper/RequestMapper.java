package ru.practicum.mapper;

import lombok.experimental.UtilityClass;
import ru.practicum.entity.Request;
import ru.practicum.request.dto.RequestResponseDto;

@UtilityClass
public class RequestMapper {
    public RequestResponseDto toResponseDto(Request request) {
        return RequestResponseDto.builder()
                .id(request.getId())
                .created(request.getCreated())
                .event(request.getEventId())
                .requester(request.getRequesterId())
                .status(request.getStatus().name())
                .build();
    }
}
