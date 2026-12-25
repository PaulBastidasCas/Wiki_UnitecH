package com.wiki.wiki_unitec.security;

import com.wiki.wiki_unitec.exceptions.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimiterTest {

    private static class ManualClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    private final ManualClock clock = new ManualClock();
    private final RateLimiter limiter = new RateLimiter(clock);

    private void attempt(String key) {
        limiter.check("login", key, 3, Duration.ofMinutes(1));
    }

    @Test
    void blocksAfterTheLimitAndRecoversWhenTheWindowEnds() {
        for (int i = 0; i < 3; i++) {
            attempt("ana");
        }
        assertThatThrownBy(() -> attempt("ana")).isInstanceOf(TooManyRequestsException.class);
        assertThatCode(() -> attempt("luis")).doesNotThrowAnyException();

        clock.now = clock.now.plusSeconds(60);
        assertThatCode(() -> attempt("ana")).doesNotThrowAnyException();
    }
}
