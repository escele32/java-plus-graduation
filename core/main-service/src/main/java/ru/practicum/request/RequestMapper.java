package ru.practicum.request;

import lombok.experimental.UtilityClass;
import ru.practicum.request.dto.RequestResponseDto;

@UtilityClass
public class RequestMapper {
    public RequestResponseDto toResponseDto(Request request) {
        return RequestResponseDto.builder()
                .created(request.getCreated())
                .event(request.getEvent().getId())
                .id(request.getId())
                .requester(request.getRequester().getId())
                .status(request.getStatus().name())
                .build();
    }
}
