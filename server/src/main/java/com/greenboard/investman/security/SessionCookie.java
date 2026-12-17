package com.greenboard.investman.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Builds the {@code Set-Cookie} value that starts or ends the sign-in session. */
@Component
public class SessionCookie {

    private final Duration lifetime;
    private final boolean secure;

    public SessionCookie(@Value("${app.jwt.expiration-ms}") long expirationMs,
                         @Value("${app.session-cookie.secure:true}") boolean secure) {
        this.lifetime = Duration.ofMillis(expirationMs);
        this.secure = secure;
    }

    public String issue(String token) {
        return build(token, lifetime);
    }

    public String clear() {
        return build("", Duration.ZERO);
    }

    private String build(String value, Duration maxAge) {
        return ResponseCookie.from(JwtAuthenticationFilter.SESSION_COOKIE, value)
                .httpOnly(true).secure(secure).sameSite("Strict").path("/api").maxAge(maxAge)
                .build().toString();
    }
}
