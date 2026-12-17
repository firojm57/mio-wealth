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

    public User(String userId, String password, String tenantSchema, String email) {
        this.userId = userId;
        this.password = password;
        this.tenantSchema = tenantSchema;
        this.email = email;
    }
}
