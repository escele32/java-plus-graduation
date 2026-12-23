package ru.practicum.event.feign;

import org.springframework.cloud.openfeign.FeignClient;
import ru.practicum.event.breaker.UserInternalClientFallbackFactory;
import ru.practicum.user.client.UserInternalApi;

@FeignClient(name = "user-service", fallbackFactory = UserInternalClientFallbackFactory.class)
public interface UserInternalClient extends UserInternalApi {
}
