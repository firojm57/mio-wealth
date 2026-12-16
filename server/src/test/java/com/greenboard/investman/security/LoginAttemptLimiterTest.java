package com.greenboard.investman.security;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class LoginAttemptLimiterTest {

    private static final Duration FIFTEEN = LoginAttemptLimiter.FIFTEEN_MINUTES;

    private Instant now = Instant.parse("2026-12-16T10:00:00Z");
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    });

    @Test
    void blocksForFifteenMinutesFromTheLastAttempt() {
        for (int i = 0; i < 5; i++) {
            limiter.check("user:firoj", 5, FIFTEEN);
            limiter.record("user:firoj", FIFTEEN);
            now = now.plus(Duration.ofMinutes(2));
        }
        now = now.minus(Duration.ofMinutes(2)); // the fifth failure was at 10:08

        LoginAttemptLimiter.TooManyAttemptsException blocked = catchThrowableOfType(
                LoginAttemptLimiter.TooManyAttemptsException.class, () -> limiter.check("user:firoj", 5, FIFTEEN));
        assertThat(blocked.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(blocked.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("900");
        assertThat(blocked.getReason()).isEqualTo("Too many attempts. Please try again in 15 minutes.");

        now = now.plus(Duration.ofMinutes(14));
        assertThatCode(() -> limiter.check("user:firoj", 5, FIFTEEN)).isInstanceOf(LoginAttemptLimiter.TooManyAttemptsException.class);
        now = now.plus(Duration.ofMinutes(1));
        assertThatCode(() -> limiter.check("user:firoj", 5, FIFTEEN)).doesNotThrowAnyException();
    }

    @Test
    void oldAttemptsExpireAndClearResets() {
        for (int i = 0; i < 4; i++) {
            limiter.record("user:firoj", FIFTEEN);
        }
        now = now.plus(Duration.ofMinutes(15));
        limiter.record("user:firoj", FIFTEEN);
        assertThatCode(() -> limiter.check("user:firoj", 5, FIFTEEN)).doesNotThrowAnyException();

        for (int i = 0; i < 4; i++) {
            limiter.record("user:firoj", FIFTEEN);
        }
        assertThatCode(() -> limiter.check("user:firoj", 5, FIFTEEN)).isInstanceOf(LoginAttemptLimiter.TooManyAttemptsException.class);
        limiter.clear("user:firoj");
        assertThatCode(() -> limiter.check("user:firoj", 5, FIFTEEN)).doesNotThrowAnyException();
        assertThatCode(() -> limiter.check("user:someone-else", 5, FIFTEEN)).doesNotThrowAnyException();
    }
}
