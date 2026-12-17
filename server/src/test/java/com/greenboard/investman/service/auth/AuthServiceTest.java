package com.greenboard.investman.service.auth;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.multitenancy.TenantProvisioningService;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.security.JwtTokenProvider;
import com.greenboard.investman.security.LoginAttemptLimiter;
import com.greenboard.investman.service.auth.impl.AuthServiceImpl;
import com.greenboard.investman.vo.auth.AuthRequestVO;
import com.greenboard.investman.vo.auth.UserRegisterVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    @Mock private UserRepository userRepository;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private TenantProvisioningService tenants;
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(userRepository, ENCODER, jwtTokenProvider, tenants, new LoginAttemptLimiter(), "2026-12-17");
    }

    @Test
    void passwordSameAsUserIdIsRejected() {
        assertStatus(() -> service.register(signUp("firoj123", "Firoj123"), "1.1.1.1"), HttpStatus.BAD_REQUEST);
        verify(tenants, never()).provisionTenant(anyString());
    }

    @Test
    void takenUserIdIgnoringCaseIs409() {
        when(userRepository.existsByUserIdIgnoreCase("firoj")).thenReturn(true);
        assertStatus(() -> service.register(signUp("firoj", "Str0ng!Passw0rd"), "1.1.1.1"), HttpStatus.CONFLICT);
        verify(tenants, never()).provisionTenant(anyString());
    }

    @Test
    void emailUsedByAnotherAccountIs409() {
        when(userRepository.existsByEmailIgnoreCase("f@example.com")).thenReturn(true);
        assertStatus(() -> service.register(signUp("firoj", "Str0ng!Passw0rd"), "1.1.1.1"), HttpStatus.CONFLICT);
        verify(tenants, never()).provisionTenant(anyString());
    }

    @Test
    void failedProfileSetupLeavesNoLoginAndNoSchema() {
        doThrow(new IllegalStateException("insert failed")).when(tenants)
                .initTenantProfile(anyString(), any(), any(), any(), any(), any());

        assertThatThrownBy(() -> service.register(signUp("firoj", "Str0ng!Passw0rd"), "1.1.1.1"))
                .isInstanceOf(IllegalStateException.class);
        verify(tenants).dropTenant(startsWith("tenant_"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void sameUserIdSavedAtTheSameTimeIs409AndDropsTheSchema() {
        when(userRepository.save(any())).thenThrow(new DataIntegrityViolationException("ux_user_login_user_id_lower"));
        assertStatus(() -> service.register(signUp("firoj", "Str0ng!Passw0rd"), "1.1.1.1"), HttpStatus.CONFLICT);
        verify(tenants).dropTenant(startsWith("tenant_"));
    }

    @Test
    void sixthTryAfterFiveWrongPasswordsIsRefusedEvenIfRight() {
        User user = new User("Firoj", ENCODER.encode("Str0ng!Passw0rd"), "tenant_x", "firoj@example.com", "2026-12-17");
        when(userRepository.findByUserIdIgnoreCase(anyString())).thenReturn(Optional.of(user));
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> service.login(signIn("firoj", "wrong-password"), "1.1.1." + ThreadLocalRandom.current().nextDouble()))
                    .isInstanceOf(BadCredentialsException.class).hasMessage("Invalid user ID or password.");
        }
        assertStatus(() -> service.login(signIn("FIROJ", "Str0ng!Passw0rd"), "2.2.2.2"), HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void unknownUserGetsTheSameMessageAsAWrongPassword() {
        when(userRepository.findByUserIdIgnoreCase("ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.login(signIn("ghost", "whatever1"), "1.1.1.1"))
                .isInstanceOf(BadCredentialsException.class).hasMessage("Invalid user ID or password.");
    }

    @Test
    void signInIgnoresCaseAndKeepsTheStoredId() {
        when(userRepository.findByUserIdIgnoreCase("firoj"))
                .thenReturn(Optional.of(new User("Firoj", ENCODER.encode("Str0ng!Passw0rd"), "tenant_x", "firoj@example.com", "2026-12-17")));
        when(jwtTokenProvider.generateToken("Firoj", "tenant_x")).thenReturn("token");
        assertThat(service.login(signIn("firoj", "Str0ng!Passw0rd"), "1.1.1.1").getUserId()).isEqualTo("Firoj");
    }

    private static void assertStatus(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, HttpStatus status) {
        assertThatThrownBy(call).isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode()).isEqualTo(status));
    }

    private static UserRegisterVO signUp(String userId, String password) {
        UserRegisterVO vo = new UserRegisterVO();
        vo.setUserId(userId);
        vo.setPassword(password);
        vo.setFirstName("Firoj");
        vo.setLastName("M");
        vo.setEmail("f@example.com");
        return vo;
    }

    private static AuthRequestVO signIn(String userId, String password) {
        AuthRequestVO vo = new AuthRequestVO();
        vo.setUserId(userId);
        vo.setPassword(password);
        return vo;
    }
}
