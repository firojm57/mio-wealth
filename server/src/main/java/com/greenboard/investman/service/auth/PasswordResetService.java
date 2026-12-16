package com.greenboard.investman.service.auth;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.security.LoginAttemptLimiter;
import com.greenboard.investman.service.auth.impl.AuthServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Forgot-password flow. Each account has at most one open reset link; only the SHA-256 of its secret is stored.
 * A new request replaces the old link, and a reset clears it, so a link works once.
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    static final Duration LINK_LIFETIME = Duration.ofMinutes(30);
    static final int MAX_REQUESTS_PER_EMAIL = 3;
    static final int MAX_REQUESTS_PER_IP = 10;
    private static final Duration HOUR = Duration.ofHours(1);
    private static final String INVALID_LINK = "This link is invalid or has expired.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter limiter;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final SecureRandom random = new SecureRandom();
    private final String baseUrl;
    private final String from;
    private final String mailHost;
    private final boolean logLinks;

    public PasswordResetService(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                LoginAttemptLimiter limiter,
                                ObjectProvider<JavaMailSender> mailSender,
                                @Value("${app.base-url:}") String baseUrl,
                                @Value("${app.mail.from:}") String from,
                                @Value("${spring.mail.host:}") String mailHost,
                                @Value("${app.mail.log-reset-links:false}") boolean logLinks) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        this.mailSender = mailSender;
        this.baseUrl = StringUtils.removeEnd(baseUrl, "/");
        this.from = from;
        this.mailHost = mailHost;
        this.logLinks = logLinks;
    }

    /** Answers the same way whether or not the e-mail is known; only the per-IP limit is visible (429). */
    @Transactional
    public void requestReset(String email, String clientIp) {
        String ipKey = "ip-reset:" + clientIp;
        String emailKey = "email-reset:" + email.toLowerCase(Locale.ROOT);
        limiter.check(ipKey, MAX_REQUESTS_PER_IP, HOUR);
        limiter.record(ipKey, HOUR);
        if (limiter.isBlocked(emailKey, MAX_REQUESTS_PER_EMAIL, HOUR)) {
            return;
        }
        limiter.record(emailKey, HOUR);

        userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
            byte[] secret = new byte[32];
            random.nextBytes(secret);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
            user.setResetTokenHash(sha256(token));
            user.setResetTokenExpiresAt(Instant.now().plus(LINK_LIFETIME));
            userRepository.save(user);

            String link = baseUrl + "/reset-password?token=" + token;
            if (logLinks) {
                log.info("Password reset link for '{}': {}", user.getUserId(), link);
            }
            send(user.getEmail(), "Reset your Mio Wealth password",
                    "Hi " + user.getUserId() + ",\n\nUse this link within 30 minutes to choose a new password:\n" + link
                            + "\n\nIf you didn't ask for this, you can ignore this e-mail; your password stays the same.\n");
        });
    }

    @Transactional
    public void reset(String token, String newPassword) {
        User user = userRepository.findByResetTokenHash(sha256(token))
                .filter(u -> Instant.now().isBefore(u.getResetTokenExpiresAt()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_LINK));
        AuthServiceImpl.requireNotUserId(newPassword, user.getUserId());

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        userRepository.save(user);
        limiter.clear("user:" + user.getUserId().toLowerCase(Locale.ROOT));

        send(user.getEmail(), "Your Mio Wealth password was changed",
                "Hi " + user.getUserId() + ",\n\nYour password was just changed and you were signed out on every device."
                        + "\nIf this wasn't you, reset your password again now from the sign-in page.\n");
    }

    /** Sends in the background so the answer takes the same time whether or not a mail goes out. */
    private void send(String to, String subject, String text) {
        JavaMailSender sender = mailSender.getIfAvailable();
        // docker-compose passes an empty SPRING_MAIL_HOST, which still creates a sender
        if (sender == null || mailHost.isBlank() || baseUrl.isEmpty() || from.isBlank()) {
            log.warn("password reset e-mail not sent: mail is not configured");
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        CompletableFuture.runAsync(() -> sender.send(message))
                .exceptionally(e -> {
                    log.error("password reset e-mail not sent", e);
                    return null;
                });
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
