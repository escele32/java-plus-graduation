package ru.practicum.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.mapper.UserMapper;
import ru.practicum.repository.UserRepository;
import ru.practicum.user.client.UserInternalApi;
import ru.practicum.user.dto.UserResponseDto;

import java.util.List;

/**
 * Внутренний API для других микросервисов. Через Gateway не публикуется.
 */
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class InternalUserController implements UserInternalApi {
    UserRepository userRepository;

    @Override
    public ResponseEntity<UserResponseDto> getUser(Long userId) {
        return userRepository.findById(userId)
                .map(user -> ResponseEntity.ok(UserMapper.toResponseDto(user)))
                // 404 с пустым телом: Feign вернёт ResponseEntity без body, circuit breaker не сработает
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<List<UserResponseDto>> getUsers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return ResponseEntity.ok(List.of());
        }
        return ResponseEntity.ok(userRepository.findAllById(ids).stream()
                .map(UserMapper::toResponseDto)
                .toList());
    }
}
