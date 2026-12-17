package com.greenboard.investman.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Random;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Full application against the local Postgres, with a helper that signs up a fresh user. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
public abstract class ApiIntegrationTest {

    protected static final String PASSWORD = "Str0ng!Passw0rd";
    private static final Random RANDOM = new Random();

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    /** Registers a new user and returns {@code "Bearer <token>"}. */
    protected String signUpAndLogin() throws Exception {
        String userId = "it" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"Test","lastName":"User","email":"%s@example.com"}
                """.formatted(userId, PASSWORD, userId)));
        String body = mockMvc.perform(auth("/api/v1/auth/login",
                        "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(userId, PASSWORD)))
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return "Bearer " + json.get("token").asText();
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
