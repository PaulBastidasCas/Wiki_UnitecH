package com.wiki.wiki_unitec.security;

import com.wiki.wiki_unitec.exceptions.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límite de intentos por ventana fija, en memoria. Basta para una sola instancia; con varias, cada una
 * lleva su propia cuenta y convendría moverlo a Redis.
 */
@Component
public class RateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private record Window(long resetsAt, int count) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    @Autowired
    public RateLimiter() {
        this(Clock.systemUTC());
    }

    RateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Cuenta un intento y lanza {@link TooManyRequestsException} si supera {@code max} dentro de la ventana. */
    public void check(String action, String key, int max, Duration window) {
        long now = clock.millis();
        if (windows.size() > CLEANUP_THRESHOLD) {
            windows.values().removeIf(w -> w.resetsAt() <= now);
        }

        Window current = windows.compute(action + '|' + key, (k, previous) ->
                previous == null || previous.resetsAt() <= now
                        ? new Window(now + window.toMillis(), 1)
                        : new Window(previous.resetsAt(), Math.min(previous.count(), max) + 1));

        if (current.count() > max) {
            throw new TooManyRequestsException(Math.max(1, (current.resetsAt() - now + 999) / 1000));
        }
    }
}
