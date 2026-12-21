package ru.practicum.request.dto;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import ru.practicum.request.enums.RequestStatus;

import java.util.List;

/**
 * Внутренний запрос на смену статуса заявок события (без валидации лимитов:
 * проверки проводит event-service перед вызовом).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RequestStatusUpdateDto {
    List<Long> requestIds;
    RequestStatus status;
}
