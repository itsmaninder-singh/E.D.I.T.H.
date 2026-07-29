package com.upi.infra.idempotency;

import com.upi.application.payment.ports.IdempotencyKeyPort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryIdempotencyKeyAdapter implements IdempotencyKeyPort {

    private final Map<String, Instant> claimed = new ConcurrentHashMap<>();
    private static final long TTL_SECONDS = 86_400;

    @Override
    public boolean claim(String key) {
        return claimed.putIfAbsent(key, Instant.now()) == null;
    }

    @Scheduled(fixedDelay = 60_000)
    public void evictExpired() {
        Instant cutoff = Instant.now().minusSeconds(TTL_SECONDS);
        claimed.entrySet().removeIf(e -> e.getValue().isBefore(cutoff));
    }
}
