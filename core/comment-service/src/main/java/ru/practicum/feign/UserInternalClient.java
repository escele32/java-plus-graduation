package ru.practicum.feign;

import org.springframework.cloud.openfeign.FeignClient;
import ru.practicum.breaker.UserInternalClientFallbackFactory;
import ru.practicum.user.client.UserInternalApi;

@FeignClient(name = "user-service", fallbackFactory = UserInternalClientFallbackFactory.class)
public interface UserInternalClient extends UserInternalApi {
}
