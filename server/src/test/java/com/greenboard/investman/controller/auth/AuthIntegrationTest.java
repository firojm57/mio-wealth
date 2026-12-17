package com.greenboard.investman.controller.auth;

import com.greenboard.investman.support.ApiIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthIntegrationTest extends ApiIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Value("${app.legal.version}")
    private String legalVersion;

    @Test
    void weakPasswordsAndBadUserIdsAreRefused() throws Exception {
        String id = newId();
        register(id, "1").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("password: must be 8 to 72 characters")));
        register("a", PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("userId:")));
        register(id + "a", id + "a").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("password: must not be the same as the user ID"));
        register(id, "abc12345").andExpect(status().isCreated());
    }

    @Test
    void signUpWithoutAgreeingIsRefusedAndCreatesNothing() throws Exception {
        String id = newId();
        Integer schemasBefore = jdbc.queryForObject("SELECT count(*) FROM information_schema.schemata WHERE schema_name LIKE 'tenant\\_%'", Integer.class);
        for (String consent : new String[] {"", ",\"consent\":false"}) {
            mockMvc.perform(auth("/api/v1/auth/register", """
                    {"userId":"%s","password":"%s","firstName":"T","lastName":"U","email":"%s@example.com"%s}
                    """.formatted(id, PASSWORD, id, consent)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("consent: you must accept the terms to create an account"));
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_login WHERE user_id = ?", Integer.class, id)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.schemata WHERE schema_name LIKE 'tenant\\_%'", Integer.class))
                .isEqualTo(schemasBefore);
    }

    @Test
    void signUpRecordsWhenAndToWhichTextTheUserAgreed() throws Exception {
        String id = newId();
        Instant before = Instant.now().minusSeconds(1);
        register(id, PASSWORD).andExpect(status().isCreated());
        Map<String, Object> row = jdbc.queryForMap("SELECT consented_at, consent_version FROM user_login WHERE user_id = ?", id);
        assertThat(((Timestamp) row.get("consented_at")).toInstant()).isBetween(before, Instant.now());
        assertThat(row.get("consent_version")).isEqualTo(legalVersion);
    }

    @Test
    void theLegalPagesShowTheVersionTheServerRecords() throws Exception {
        String ui = Files.readString(Path.of("../imui/src/app/components/legal/legal.ts"));
        assertThat(ui).contains("LEGAL_VERSION = '" + legalVersion + "'");
    }

    @Test
    void userIdsIgnoreLetterCase() throws Exception {
        String id = "Case" + newId();
        register(id, PASSWORD).andExpect(status().isCreated());
        register(id.toLowerCase(), PASSWORD).andExpect(status().isConflict());
        Integer schemas = jdbc.queryForObject("SELECT count(*) FROM user_login WHERE lower(user_id) = ?", Integer.class, id.toLowerCase());
        org.assertj.core.api.Assertions.assertThat(schemas).isEqualTo(1);

        mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(id.toUpperCase(), PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(id));
    }

    @Test
    void sixthTryForOneUserIsRefusedWithRetryAfter() throws Exception {
        String id = newId();
        register(id, PASSWORD).andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            login(id, "wrong-password").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid user ID or password."));
        }
        login(id, PASSWORD).andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "900"))
                .andExpect(jsonPath("$.message").value("Too many attempts. Please try again in 15 minutes."));
    }

    @Test
    void apiDocsAreOnInTheLocalProfile() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    private ResultActions register(String userId, String password) throws Exception {
        return mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"Test","lastName":"User","email":"%s@example.com","consent":true}
                """.formatted(userId, password, UUID.randomUUID())));
    }

    private ResultActions login(String userId, String password) throws Exception {
        return mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(userId, password)));
    }

    private static String newId() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
