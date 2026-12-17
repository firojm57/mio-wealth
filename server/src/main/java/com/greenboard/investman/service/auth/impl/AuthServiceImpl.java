package com.greenboard.investman.service.auth.impl;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.multitenancy.TenantProvisioningService;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.security.JwtTokenProvider;
import com.greenboard.investman.security.LoginAttemptLimiter;
import com.greenboard.investman.service.auth.AuthService;
import com.greenboard.investman.util.APIConstants;
import com.greenboard.investman.vo.auth.AuthRequestVO;
import com.greenboard.investman.vo.auth.AuthResponseVO;
import com.greenboard.investman.vo.auth.UserRegisterVO;
import com.greenboard.investman.vo.common.StatusVO;
import com.greenboard.investman.vo.user.UserProfileVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.UUID;

import static com.greenboard.investman.security.LoginAttemptLimiter.FIFTEEN_MINUTES;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    static final int MAX_FAILED_SIGN_INS_PER_USER = 5;
    static final int MAX_SIGN_INS_PER_IP = 20;
    static final int MAX_SIGN_UPS_PER_IP = 5;
    private static final String BAD_CREDENTIALS = "Invalid user ID or password.";
    private static final String TAKEN = "That user ID is already taken.";
    private static final String EMAIL_TAKEN = "That e-mail is already used by another account.";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TenantProvisioningService tenantProvisioningService;
    private final LoginAttemptLimiter limiter;
    private final String legalVersion;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider,
                           TenantProvisioningService tenantProvisioningService,
                           LoginAttemptLimiter limiter,
                           @Value("${app.legal.version}") String legalVersion) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.tenantProvisioningService = tenantProvisioningService;
        this.limiter = limiter;
        this.legalVersion = legalVersion;
    }

    @Override
    public AuthResponseVO login(AuthRequestVO request, String clientIp) {
        String userKey = "user:" + request.getUserId().toLowerCase(Locale.ROOT);
        String ipKey = "ip-login:" + clientIp;
        limiter.check(ipKey, MAX_SIGN_INS_PER_IP, FIFTEEN_MINUTES);
        limiter.check(userKey, MAX_FAILED_SIGN_INS_PER_USER, FIFTEEN_MINUTES);
        limiter.record(ipKey, FIFTEEN_MINUTES);

        User user = userRepository.findByUserIdIgnoreCase(request.getUserId())
                .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPassword()))
                .orElseThrow(() -> {
                    limiter.record(userKey, FIFTEEN_MINUTES);
                    return new BadCredentialsException(BAD_CREDENTIALS);
                });
        limiter.clear(userKey);

        String token = jwtTokenProvider.generateToken(user.getUserId(), user.getTenantSchema());

        UserProfileVO profileVO = tenantProvisioningService.getTenantProfile(user.getTenantSchema());
        if (profileVO == null) {
            profileVO = new UserProfileVO();
            profileVO.setFirstName(user.getUserId());
            profileVO.setLastName("");
            profileVO.setEmail("");
        }

        log.info("User '{}' on tenant '{}' authenticated successfully via JWT", user.getUserId(), user.getTenantSchema());
        return new AuthResponseVO(token, user.getUserId(), profileVO);
    }

    /** Creates the schema and profile first and the login last, dropping the schema if any step fails. */
    @Override
    public StatusVO register(UserRegisterVO request, String clientIp) {
        String ipKey = "ip-register:" + clientIp;
        limiter.check(ipKey, MAX_SIGN_UPS_PER_IP, FIFTEEN_MINUTES);
        limiter.record(ipKey, FIFTEEN_MINUTES);

        requireNotUserId(request.getPassword(), request.getUserId());
        if (userRepository.existsByUserIdIgnoreCase(request.getUserId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, TAKEN);
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }

        String tenantSchema = "tenant_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        try {
            tenantProvisioningService.provisionTenant(tenantSchema);
            tenantProvisioningService.initTenantProfile(tenantSchema, request.getFirstName(), request.getMiddleName(),
                    request.getLastName(), request.getEmail(), request.getMobile());
            userRepository.save(new User(request.getUserId(), passwordEncoder.encode(request.getPassword()), tenantSchema,
                    request.getEmail(), legalVersion));
        } catch (RuntimeException e) {
            tenantProvisioningService.dropTenant(tenantSchema);
            if (e instanceof DataIntegrityViolationException) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "That user ID or e-mail is already used.");
            }
            throw e;
        }

        log.info("Successfully registered user '{}' and provisioned schema '{}'", request.getUserId(), tenantSchema);
        StatusVO status = new StatusVO();
        status.setStatus(APIConstants.LOGIN_STATUS_SUCCESS);
        return status;
    }

    /** Sign-up rule shared with password reset. */
    public static void requireNotUserId(String password, String userId) {
        if (password.equalsIgnoreCase(userId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "password: must not be the same as the user ID");
        }
    }
}
