package com.greenboard.investman.service.auth;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.security.LoginAttemptLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    @Mock private UserRepository userRepository;
    @Mock private JavaMailSender mailSender;
    @Mock private ObjectProvider<JavaMailSender> mailSenderProvider;
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        lenient().when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        service = new PasswordResetService(userRepository, ENCODER, new LoginAttemptLimiter(), mailSenderProvider,
                "https://miowealth.in/", "noreply@miowealth.in", "smtp.example.com", false);
    }

    @Test
    void knownEmailGetsALinkAndOnlyItsHashIsStored() {
        User user = user();
        when(userRepository.findByEmailIgnoreCase("F@Example.com")).thenReturn(Optional.of(user));

        service.requestReset("F@Example.com", "1.1.1.1");

        String token = sentToken();
        assertThat(user.getResetTokenHash()).hasSize(64).doesNotContain(token);
        assertThat(user.getResetTokenExpiresAt()).isBetween(Instant.now().plusSeconds(29 * 60), Instant.now().plusSeconds(31 * 60));
    }

    @Test
    void unknownEmailSendsNothing() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        service.requestReset("nobody@example.com", "1.1.1.1");
        verify(mailSender, after()).send(any(SimpleMailMessage.class));
    }

    @Test
    void fourthRequestForOneEmailWithinAnHourSendsNothing() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user()));
        for (int i = 0; i < 4; i++) {
            service.requestReset("f@example.com", "1.1.1." + i);
        }
        verify(userRepository, times(3)).save(any());
    }

    @Test
    void eleventhRequestFromOneAddressIs429() {
        for (int i = 0; i < 10; i++) {
            service.requestReset(i + "@example.com", "9.9.9.9");
        }
        assertThatThrownBy(() -> service.requestReset("x@example.com", "9.9.9.9"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void resetSetsThePasswordClearsTheLinkAndMarksTheChange() {
        User user = user();
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user));
        service.requestReset("f@example.com", "1.1.1.1");
        String token = sentToken();
        when(userRepository.findByResetTokenHash(user.getResetTokenHash())).thenReturn(Optional.of(user));

        service.reset(token, "N3w!Password");

        assertThat(ENCODER.matches("N3w!Password", user.getPassword())).isTrue();
        assertThat(user.getResetTokenHash()).isNull();
        assertThat(user.getPasswordChangedAt()).isNotNull();
    }

    @Test
    void expiredOrUnknownLinkIs400() {
        User user = user();
        user.setResetTokenHash("h");
        user.setResetTokenExpiresAt(Instant.now().minusSeconds(1));
        when(userRepository.findByResetTokenHash(anyString())).thenReturn(Optional.of(user), Optional.empty());

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> service.reset("token", "N3w!Password"))
                    .isInstanceOfSatisfying(ResponseStatusException.class,
                            e -> assertThat(e.getReason()).isEqualTo("This link is invalid or has expired."));
        }
        verify(userRepository, never()).save(any());
    }

    @Test
    void withoutMailSettingsNothingIsSentButTheLinkIsStillMade() {
        service = new PasswordResetService(userRepository, ENCODER, new LoginAttemptLimiter(), mailSenderProvider,
                "https://miowealth.in", "noreply@miowealth.in", "", false);
        User user = user();
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user));

        service.requestReset("f@example.com", "1.1.1.1");

        assertThat(user.getResetTokenHash()).isNotNull();
        verify(mailSender, after()).send(any(SimpleMailMessage.class));
    }

    private String sentToken() {
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(2000)).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("f@example.com");
        String text = mail.getValue().getText();
        assertThat(text).contains("https://miowealth.in/reset-password?token=");
        return text.replaceAll("(?s).*token=(\\S+).*", "$1");
    }

    private static org.mockito.verification.VerificationMode after() {
        return org.mockito.Mockito.after(300).never();
    }

    private static User user() {
        return new User("Firoj", ENCODER.encode("Old!Passw0rd"), "tenant_x", "f@example.com", "2026-12-17");
    }
}
