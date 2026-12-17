package com.greenboard.investman.controller;

import jakarta.servlet.http.Cookie;
import com.greenboard.investman.security.JwtAuthenticationFilter;
import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OperationsIntegrationTest extends ApiIntegrationTest {

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"})
    void healthAnswersUpWithStatusOnlyAndNoSignIn(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/env", "/actuator/beans", "/actuator/metrics"})
    void otherActuatorEndpointsAre404(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void everyResponseCarriesARequestIdAndA401BodyToo() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.requestId").value(matchesPattern("[0-9a-f-]{36}")));
        mockMvc.perform(get("/api/v1/categories").cookie(new Cookie(JwtAuthenticationFilter.SESSION_COOKIE, "bad.token.here")).header("X-Request-Id", "abc12345"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.requestId").value("abc12345"));
    }

    @Test
    void contentSecurityPolicyAllowsOnlyOwnScriptsAndNoFraming() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(header().string("Content-Security-Policy",
                        allOf(containsString("script-src 'self';"), containsString("frame-ancestors 'none'"))));
    }

    @Test
    void apiResponsesCarryEverySecurityHeader() throws Exception {
        Cookie token = signUpAndLogin();
        mockMvc.perform(get("/api/v1/investments").cookie(token))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-XSS-Protection", "0"))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
                .andExpect(header().string("Content-Security-Policy", "default-src 'self'; script-src 'self'; "
                        + "style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; "
                        + "frame-ancestors 'none'; base-uri 'self'; form-action 'self'"))
                .andExpect(header().string("X-Request-Id", matchesPattern("[0-9a-f-]{36}")));
        mockMvc.perform(get("/api/v1/investments")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/chunk-TESTHASH.js", "/media/font-TESTHASH.woff2"})
    void hashedUiFilesAreCachedForAYear(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "max-age=31536000, public, immutable"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "/investments"})
    void theAppPageIsNeverCached(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    }

    @Test
    void hstsIsSentWhenTheProxySaysTheRequestCameOverHttps() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(header().doesNotExist("Strict-Transport-Security"));
        mockMvc.perform(get("/login").header("X-Forwarded-Proto", "https"))
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=")));
    }
}
