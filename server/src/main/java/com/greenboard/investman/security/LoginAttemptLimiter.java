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
 * Counts sign-in, sign-up and reset attempts per key ({@code user:<id>}, {@code ip-login:<addr>}, ...) in memory.
 * Once a key has {@code max} attempts within its window it is blocked for one window from the last of them.
 * Counters are per server instance and reset on restart, which is fine while one instance runs.
 */
@Component
public class LoginAttemptLimiter {

    public static final Duration FIFTEEN_MINUTES = Duration.ofMinutes(15);

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final Clock clock;

    public LoginAttemptLimiter() {
        this(Clock.systemUTC());
    }

    LoginAttemptLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Answers 429 with {@code Retry-After} while the key is blocked. */
    public void check(String key, int max, Duration window) {
        Duration wait = waitFor(key, max, window);
        if (!wait.isZero()) {
            throw new TooManyAttemptsException(wait);
        }
    }

    public boolean isBlocked(String key, int max, Duration window) {
        return !waitFor(key, max, window).isZero();
    }

    public void record(String key, Duration window) {
        Instant now = clock.instant();
        Deque<Instant> times = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (times) {
            prune(times, now, window);
            times.addLast(now);
        }
    }

    private Duration waitFor(String key, int max, Duration window) {
        Deque<Instant> times = attempts.get(key);
        if (times == null) {
            return Duration.ZERO;
        }
        Instant now = clock.instant();
        synchronized (times) {
            if (times.size() >= max && now.isBefore(times.peekLast().plus(window))) {
                return Duration.between(now, times.peekLast().plus(window));
            }
            prune(times, now, window);
            return Duration.ZERO;
        }
    }

    public void clear(String key) {
        attempts.remove(key);
    }

    private static void prune(Deque<Instant> times, Instant now, Duration window) {
        while (!times.isEmpty() && !times.peekFirst().plus(window).isAfter(now)) {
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
