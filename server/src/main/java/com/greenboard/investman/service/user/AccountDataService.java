package com.greenboard.investman.service.user;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.multitenancy.TenantProvisioningService;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.security.LoginAttemptLimiter;
import com.greenboard.investman.service.balance.LiabilityService;
import com.greenboard.investman.service.cashflow.CashTransactionService;
import com.greenboard.investman.service.category.CategoryService;
import com.greenboard.investman.service.investment.InvestmentService;
import com.greenboard.investman.service.saving.SavingService;
import com.greenboard.investman.vo.user.AccountExportVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Locale;

import static com.greenboard.investman.security.LoginAttemptLimiter.FIFTEEN_MINUTES;

/** The user's rights over all of their data: download it, or delete the account with it. */
@Service
public class AccountDataService {

    private static final Logger log = LoggerFactory.getLogger(AccountDataService.class);
    private static final int MAX_WRONG_PASSWORDS = 5;

    private final UserProfileService profileService;
    private final InvestmentService investmentService;
    private final SavingService savingService;
    private final LiabilityService liabilityService;
    private final CashTransactionService transactionService;
    private final CategoryService categoryService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TenantProvisioningService tenantProvisioningService;
    private final LoginAttemptLimiter limiter;

    public AccountDataService(UserProfileService profileService, InvestmentService investmentService,
                              SavingService savingService, LiabilityService liabilityService,
                              CashTransactionService transactionService, CategoryService categoryService,
                              UserRepository userRepository, PasswordEncoder passwordEncoder,
                              TenantProvisioningService tenantProvisioningService, LoginAttemptLimiter limiter) {
        this.profileService = profileService;
        this.investmentService = investmentService;
        this.savingService = savingService;
        this.liabilityService = liabilityService;
        this.transactionService = transactionService;
        this.categoryService = categoryService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tenantProvisioningService = tenantProvisioningService;
        this.limiter = limiter;
    }

    @Transactional(readOnly = true)
    public AccountExportVO export(String userId) {
        return new AccountExportVO(Instant.now(), userId, profileService.getUserProfileByUserId(userId),
                investmentService.getInvestments(), savingService.getSavings(), liabilityService.getLiabilities(),
                transactionService.getAllTransactions(), categoryService.getAllCategories());
    }

    /**
     * Checks the password, deletes the sign-in record, then drops the user's schema with every record in it.
     * Wrong passwords count toward the same limit as failed sign-ins, so a stolen session can't guess it.
     */
    public void delete(String userId, String password) {
        String userKey = "user:" + userId.toLowerCase(Locale.ROOT);
        limiter.check(userKey, MAX_WRONG_PASSWORDS, FIFTEEN_MINUTES);
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!passwordEncoder.matches(password, user.getPassword())) {
            limiter.record(userKey, FIFTEEN_MINUTES);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That password is wrong.");
        }
        userRepository.delete(user);
        tenantProvisioningService.dropTenant(user.getTenantSchema());
        log.info("Deleted account '{}' and schema '{}' at the user's request", userId, user.getTenantSchema());
    }
}
