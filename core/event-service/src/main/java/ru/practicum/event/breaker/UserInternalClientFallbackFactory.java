package ru.practicum.event.breaker;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import ru.practicum.event.feign.UserInternalClient;
import ru.practicum.exception.ServiceUnavailableException;
import ru.practicum.user.dto.UserResponseDto;

import java.util.List;

@Component
@Slf4j
public class UserInternalClientFallbackFactory implements FallbackFactory<UserInternalClient> {

    @Override
    public UserInternalClient create(Throwable cause) {
        log.warn("user-service недоступен: {}", cause.getMessage());

        return new UserInternalClient() {
            @Override
            public ResponseEntity<UserResponseDto> getUser(Long userId) {
                throw new ServiceUnavailableException("user-service is temporarily unavailable");
            }

            @Override
            public ResponseEntity<List<UserResponseDto>> getUsers(List<Long> ids) {
                throw new ServiceUnavailableException("user-service is temporarily unavailable");
            }
        };
    }
}
