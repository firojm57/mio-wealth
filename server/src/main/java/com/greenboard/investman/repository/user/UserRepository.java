package com.greenboard.investman.repository.user;

import com.greenboard.investman.model.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    /** Exact match, for the user ID inside a token we issued. */
    Optional<User> findByUserId(String userId);

    Optional<User> findByUserIdIgnoreCase(String userId);

    boolean existsByUserIdIgnoreCase(String userId);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByResetTokenHash(String resetTokenHash);

    @Query("SELECT DISTINCT u.tenantSchema FROM User u WHERE u.tenantSchema IS NOT NULL")
    List<String> findAllTenantSchemas();
}
