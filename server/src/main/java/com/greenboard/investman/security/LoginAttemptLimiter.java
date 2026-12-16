package com.greenboard.investman.security;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts sign-in and sign-up attempts per key ({@code user:<id>}, {@code ip-login:<addr>}, ...) in memory.
 * Once a key has {@code max} attempts within 15 minutes it is blocked for 15 minutes from the last of them.
 * Counters are per server instance and reset on restart, which is fine while one instance runs.
 */
@Component
public class LoginAttemptLimiter {

    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptLimiter() {
        this(Clock.systemUTC());
    }

    LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Answers 429 with {@code Retry-After} while the key is blocked. */
    public void check(String key, int max) {
        Deque<Instant> times = attempts.get(key);
        if (times == null) {
            return;
        }
        Instant now = clock.instant();
        synchronized (times) {
            if (times.size() >= max && now.isBefore(times.peekLast().plus(WINDOW))) {
                throw new TooManyAttemptsException(Duration.between(now, times.peekLast().plus(WINDOW)));
            }
            prune(times, now);
        }
    }

    public void record(String key) {
        Instant now = clock.instant();
        Deque<Instant> times = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (times) {
            prune(times, now);
            times.addLast(now);
        }
    }

    public void clear(String key) {
        attempts.remove(key);
    }

    private static void prune(Deque<Instant> times, Instant now) {
        while (!times.isEmpty() && !times.peekFirst().plus(WINDOW).isAfter(now)) {
            times.removeFirst();
        }
    }

    static class TooManyAttemptsException extends ResponseStatusException {
        private final long seconds;

        TooManyAttemptsException(Duration wait) {
            super(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Please try again in " + minutes(wait) + ".");
            this.seconds = Math.max(1, (wait.toMillis() + 999) / 1000);
        }

        private static String minutes(Duration wait) {
            long minutes = Math.max(1, (wait.toMillis() + 59_999) / 60_000);
            return minutes == 1 ? "1 minute" : minutes + " minutes";
        }

        @Override
        public HttpHeaders getHeaders() {
            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(seconds));
            return headers;
        }
    }
}
