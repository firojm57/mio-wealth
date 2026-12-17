package com.greenboard.investman.controller.auth;

import com.greenboard.investman.security.JwtAuthenticationFilter;
import com.greenboard.investman.support.ApiIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {"spring.mail.host=smtp.example.com", "app.mail.from=noreply@example.com"})
class AccountRecoveryIntegrationTest extends ApiIntegrationTest {

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void resetWithTheEmailedLinkChangesThePasswordAndEndsOldSessions() throws Exception {
        String id = "r" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        mockMvc.perform(auth("/api/v1/auth/register", """
                {"userId":"%s","password":"%s","firstName":"Test","lastName":"User","email":"%s@Example.com","consent":true}
                """.formatted(id, PASSWORD, id))).andExpect(status().isCreated());
        Cookie oldSession = login(id, PASSWORD, null);
        Thread.sleep(1100); // tokens carry whole seconds; the reset must land in a later second

        mockMvc.perform(auth("/api/v1/auth/forgot-password", "{\"email\":\"%s@EXAMPLE.com\"}".formatted(id)))
                .andExpect(status().isAccepted());
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(2000)).send(mail.capture());
        String token = mail.getValue().getText().replaceAll("(?s).*token=(\\S+).*", "$1");
        reset(mailSender);

        mockMvc.perform(auth("/api/v1/auth/reset-password", "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(token, id)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("password: must not be the same as the user ID"));
        mockMvc.perform(auth("/api/v1/auth/reset-password", "{\"token\":\"%s\",\"password\":\"N3w!Password\"}".formatted(token)))
                .andExpect(status().isNoContent());
        verify(mailSender, timeout(2000)).send(any(SimpleMailMessage.class)); // "password was changed" notice

        mockMvc.perform(auth("/api/v1/auth/reset-password", "{\"token\":\"%s\",\"password\":\"An0ther!Pass\"}".formatted(token)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This link is invalid or has expired."));
        mockMvc.perform(get("/api/v1/categories").cookie(oldSession))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Your password was changed. Please sign in again."));
        mockMvc.perform(auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(id, PASSWORD)))
                .andExpect(status().isUnauthorized());
        Cookie newSession = login(id, "N3w!Password", oldSession); // the stale cookie does not block signing in again
        mockMvc.perform(get("/api/v1/categories").cookie(newSession)).andExpect(status().isOk());
    }

    @Test
    void unknownEmailGetsTheSameAnswerAndNoMail() throws Exception {
        mockMvc.perform(auth("/api/v1/auth/forgot-password", "{\"email\":\"nobody-%s@example.com\"}".formatted(UUID.randomUUID())))
                .andExpect(status().isAccepted());
        verify(mailSender, after(500).never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void secondAccountWithTheSameEmailIs409() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String json = "{\"userId\":\"%s\",\"password\":\"%s\",\"firstName\":\"T\",\"lastName\":\"U\",\"email\":\"%s\",\"consent\":true}";
        mockMvc.perform(auth("/api/v1/auth/register", json.formatted("a" + UUID.randomUUID().toString().substring(0, 8), PASSWORD, email)))
                .andExpect(status().isCreated());
        mockMvc.perform(auth("/api/v1/auth/register", json.formatted("b" + UUID.randomUUID().toString().substring(0, 8), PASSWORD, email.toUpperCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("That e-mail is already used by another account."));
    }

    private Cookie login(String id, String password, Cookie previous) throws Exception {
        var request = auth("/api/v1/auth/login", "{\"userId\":\"%s\",\"password\":\"%s\"}".formatted(id, password));
        if (previous != null) request.cookie(previous);
        return mockMvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getCookie(JwtAuthenticationFilter.SESSION_COOKIE);
    }
}
