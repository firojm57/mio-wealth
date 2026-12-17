package com.greenboard.investman.support;

import tools.jackson.databind.ObjectMapper;
import com.greenboard.investman.security.JwtAuthenticationFilter;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Random;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Full application against the local Postgres, with a helper that signs up a fresh user. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Import(ApiIntegrationTest.SendCsrfToken.class)
public abstract class ApiIntegrationTest {

    /**
     * Every request carries the XSRF-TOKEN cookie and the matching X-XSRF-TOKEN header, as the UI's do, so the real
     * cookie check runs on every test; {@code SessionCookieIntegrationTest} covers requests without them.
     */
    @TestConfiguration
    static class SendCsrfToken {
        @Bean
        MockMvcBuilderCustomizer csrfOnEveryRequest() {
            return builder -> builder.defaultRequest(get("/").cookie(new Cookie("XSRF-TOKEN", "test-token"))
                    .header("X-XSRF-TOKEN", "test-token"));
        }
    }

    protected static final String PASSWORD = "Str0ng!Passw0rd";
    private static final Random RANDOM = new Random();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    /** Registers a new user and returns the session cookie that sign-in set. */
    protected Cookie signUpAndLogin() throws Exception {
        String userId = "it" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"Test","lastName":"User","email":"%s@example.com","consent":true}
                """.formatted(userId, PASSWORD, userId)));
        return mockMvc.perform(auth("/api/v1/auth/login",
                        "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(userId, PASSWORD)))
                .andReturn().getResponse().getCookie(JwtAuthenticationFilter.SESSION_COOKIE);
    }

    /** A sign-up or sign-in from its own random IP, so tests never share the per-IP attempt limits. */
    protected static MockHttpServletRequestBuilder auth(String path, String json) {
        String ip = "10.%d.%d.%d".formatted(RANDOM.nextInt(256), RANDOM.nextInt(256), RANDOM.nextInt(256));
        return post(path).contentType(MediaType.APPLICATION_JSON).content(json).with(r -> {
            r.setRemoteAddr(ip);
            return r;
        });
    }
}
