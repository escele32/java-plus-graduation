package ru.practicum.user.client;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import ru.practicum.user.dto.UserResponseDto;
import ru.practicum.util.ApiPath;

import java.util.List;

/**
 * Внутреннее API сервиса пользователей для остальных сервисов.
 * Реализация: user-service (InternalUserController).
 * Вызовы: Feign-клиенты других сервисов, расширяющие этот интерфейс.
 * Ошибки 404 отдаются пустым телом, чтобы Feign не считал их сбоем сервиса.
 */
public interface UserInternalApi {

    @GetMapping(ApiPath.INTERNAL + ApiPath.USERS + ApiPath.US_ID)
    ResponseEntity<UserResponseDto> getUser(@PathVariable Long userId);

    @GetMapping(ApiPath.INTERNAL + ApiPath.USERS)
    ResponseEntity<List<UserResponseDto>> getUsers(@RequestParam(value = "ids", required = false) List<Long> ids);
}
