package ru.practicum.feign;

import org.springframework.cloud.openfeign.FeignClient;
import ru.practicum.breaker.EventInternalClientFallbackFactory;
import ru.practicum.event.client.EventInternalApi;

@FeignClient(name = "event-service", fallbackFactory = EventInternalClientFallbackFactory.class)
public interface EventInternalClient extends EventInternalApi {
}
