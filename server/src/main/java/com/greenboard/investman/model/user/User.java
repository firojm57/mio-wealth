package com.greenboard.investman.model.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_login", schema = "public")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "user_id", length = 100, nullable = false, unique = true)
    private String userId;

    @Column(name = "password", nullable = false)
    private String password;

    @Column(name = "tenant_schema", length = 64, nullable = false, unique = true)
    private String tenantSchema;

    @Column(name = "email", length = 150, nullable = false)
    private String email;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    @Column(name = "reset_token_hash", length = 64)
    private String resetTokenHash;

    @Column(name = "reset_token_expires_at")
    private Instant resetTokenExpiresAt;

    @Column(name = "consented_at", nullable = false, updatable = false)
    private Instant consentedAt;

    @Column(name = "consent_version", length = 20, nullable = false, updatable = false)
    private String consentVersion;

    /** A new account, whose owner accepted version {@code consentVersion} of the terms and privacy notice just now. */
    public User(String userId, String password, String tenantSchema, String email, String consentVersion) {
        this.userId = userId;
        this.password = password;
        this.tenantSchema = tenantSchema;
        this.email = email;
        this.consentedAt = Instant.now();
        this.consentVersion = consentVersion;
    }
}
