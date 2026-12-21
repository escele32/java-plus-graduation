package ru.practicum.event.feign;

import org.springframework.cloud.openfeign.FeignClient;
import ru.practicum.event.breaker.RequestInternalClientFallbackFactory;
import ru.practicum.request.client.RequestInternalApi;

@FeignClient(name = "request-service", fallbackFactory = RequestInternalClientFallbackFactory.class)
public interface RequestInternalClient extends RequestInternalApi {
}
