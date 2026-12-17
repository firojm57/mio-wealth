package com.greenboard.investman.controller.auth;

import com.greenboard.investman.security.JwtAuthenticationFilter;
import com.greenboard.investman.service.auth.AuthService;
import com.greenboard.investman.service.auth.PasswordResetService;
import com.greenboard.investman.vo.auth.AuthRequestVO;
import com.greenboard.investman.vo.auth.AuthResponseVO;
import com.greenboard.investman.vo.auth.ForgotPasswordRequestVO;
import com.greenboard.investman.vo.auth.ResetPasswordRequestVO;
import com.greenboard.investman.vo.auth.UserRegisterVO;
import com.greenboard.investman.vo.common.StatusVO;
import jakarta.servlet.http.HttpServletRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "1. Authentication", description = "User registration, sign-in and sign-out with an HttpOnly session cookie, and password recovery")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final PasswordResetService passwordResetService;
    private final Duration sessionLifetime;
    private final boolean secureCookie;

    public AuthController(AuthService authService, PasswordResetService passwordResetService,
                          @Value("${app.jwt.expiration-ms}") long expirationMs,
                          @Value("${app.session-cookie.secure:true}") boolean secureCookie) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
        this.sessionLifetime = Duration.ofMillis(expirationMs);
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    @Operation(summary = "User Login", description = "Authenticates user credentials and sets the 24-hour session in an HttpOnly cookie; the body holds the user ID and profile.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully authenticated"),
            @ApiResponse(responseCode = "401", description = "Invalid user ID or password"),
            @ApiResponse(responseCode = "429", description = "Too many attempts; see Retry-After")
    })
    public ResponseEntity<AuthResponseVO> login(@Valid @RequestBody AuthRequestVO request, HttpServletRequest http) {
        log.info("Processing login request for user '{}'", request.getUserId());
        AuthResponseVO response = authService.login(request, http.getRemoteAddr());
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, sessionCookie(response.getToken(), sessionLifetime)).body(response);
    }

    @PostMapping("/logout")
    @Operation(summary = "Sign out", description = "Clears the session cookie. Works with or without a valid session.")
    @ApiResponse(responseCode = "204", description = "Signed out")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, sessionCookie("", Duration.ZERO)).build();
    }

    private String sessionCookie(String value, Duration maxAge) {
        return ResponseCookie.from(JwtAuthenticationFilter.SESSION_COOKIE, value)
                .httpOnly(true).secure(secureCookie).sameSite("Strict").path("/api").maxAge(maxAge)
                .build().toString();
    }

    @PostMapping("/register")
    @Operation(summary = "User Registration", description = "Provisions an isolated tenant schema, seeds the user profile, then saves the login; any failure undoes the schema.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User registered and tenant provisioned successfully"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "409", description = "User ID already taken (letter case ignored)"),
            @ApiResponse(responseCode = "429", description = "Too many attempts; see Retry-After")
    })
    public ResponseEntity<StatusVO> register(@Valid @RequestBody UserRegisterVO request, HttpServletRequest http) {
        log.info("Processing registration request for user '{}'", request.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, http.getRemoteAddr()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset", description = "E-mails a 30-minute, single-use reset link if an account uses this e-mail. The answer is the same either way.")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Accepted; a link is sent only if the e-mail is known"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "429", description = "Too many requests from this address; see Retry-After")
    })
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequestVO request, HttpServletRequest http) {
        passwordResetService.requestReset(request.email(), http.getRemoteAddr());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset the password", description = "Sets a new password with the token from the reset link and ends every earlier session.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password changed"),
            @ApiResponse(responseCode = "400", description = "Invalid or expired link, or the password breaks the sign-up rules")
    })
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequestVO request) {
        passwordResetService.reset(request.token(), request.password());
        return ResponseEntity.noContent().build();
    }
}
