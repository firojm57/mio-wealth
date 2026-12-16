package com.greenboard.investman.service.balance;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.liability.Liability;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.liability.LiabilityRepository;
import com.greenboard.investman.service.balance.impl.LiabilityServiceImpl;
import com.greenboard.investman.vo.balance.LiabilityItemVO;
import com.greenboard.investman.vo.balance.LiabilityRequestVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiabilityServiceTest {

    @Mock private LiabilityRepository liabilityRepository;
    @Mock private FinancialCategoryRepository categoryRepository;
    private LiabilityService service;

    @BeforeEach
    void setUp() {
        service = new LiabilityServiceImpl(liabilityRepository, categoryRepository);
    }

    @Test
    void updateChangesTheDebtAndKeepsWhenItWasAdded() {
        LocalDateTime added = LocalDateTime.of(2026, 1, 1, 10, 0);
        Liability existing = new Liability();
        existing.setId("d1");
        existing.setCreatedAt(added);
        when(liabilityRepository.findById("d1")).thenReturn(Optional.of(existing));
        when(categoryRepository.findById("HOME_LOAN")).thenReturn(Optional.of(category("HOME_LOAN", DomainType.LIABILITY)));
        when(liabilityRepository.save(any(Liability.class))).thenAnswer(inv -> inv.getArgument(0));

        LiabilityItemVO updated = service.updateLiability("d1", request(" HDFC Home Loan ", "HOME_LOAN", "3420000"));

        assertEquals("HDFC Home Loan", updated.getName());
        assertEquals(new BigDecimal("3420000"), updated.getAmount());
        assertEquals("Paid on time", updated.getRemarks());
        assertEquals(added, updated.getCreatedAt());
    }

    @Test
    void nonDebtCategoryIsRejected() {
        when(categoryRepository.findById("SALARY")).thenReturn(Optional.of(category("SALARY", DomainType.INCOME)));

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.createLiability(request("x", "SALARY", "1000")));
        verify(liabilityRepository, never()).save(any());
    }

    @Test
    void unknownDebtIsNotFound() {
        when(liabilityRepository.findById("missing")).thenReturn(Optional.empty());

        assertStatus(HttpStatus.NOT_FOUND, () -> service.getLiability("missing"));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.updateLiability("missing", request("x", "HOME_LOAN", "1")));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.deleteLiability("missing"));
    }

    private static void assertStatus(HttpStatus status, Runnable call) {
        assertEquals(status, assertThrows(ResponseStatusException.class, call::run).getStatusCode());
    }

    private static FinancialCategory category(String code, DomainType domain) {
        return FinancialCategory.builder().code(code).name(code).domain(domain).build();
    }

    private static LiabilityRequestVO request(String name, String category, String amount) {
        return new LiabilityRequestVO(name, category, new BigDecimal(amount), new BigDecimal("8.5"), "Paid on time", null);
    }
}
