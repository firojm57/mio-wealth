package com.greenboard.investman.service.saving;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.saving.Saving;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.saving.SavingRepository;
import com.greenboard.investman.vo.saving.SavingRequestVO;
import com.greenboard.investman.vo.saving.SavingVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SavingServiceTest {

    @Mock private SavingRepository savingRepository;
    @Mock private FinancialCategoryRepository categoryRepository;
    private SavingService service;

    @BeforeEach
    void setUp() {
        service = new SavingService(savingRepository, categoryRepository);
    }

    @Test
    void createStoresTheAccount() {
        when(categoryRepository.findById("PPF")).thenReturn(Optional.of(category("PPF", DomainType.SAVING)));
        when(savingRepository.save(any(Saving.class))).thenAnswer(inv -> inv.getArgument(0));

        SavingVO saved = service.createSaving(request("  SBI PPF ", "PPF"));

        assertEquals("SBI PPF", saved.name());
        assertEquals("PPF", saved.categoryCode());
        assertEquals(new BigDecimal("450000.00"), saved.amount());
        assertEquals(new BigDecimal("7.10"), saved.interestRate());
    }

    @Test
    void nonSavingCategoryIsRejected() {
        when(categoryRepository.findById("STOCKS")).thenReturn(Optional.of(category("STOCKS", DomainType.INVESTMENT)));

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.createSaving(request("x", "STOCKS")));
        verify(savingRepository, never()).save(any());
    }

    @Test
    void unknownCategoryIsRejected() {
        when(categoryRepository.findById("NOPE")).thenReturn(Optional.empty());

        assertStatus(HttpStatus.BAD_REQUEST, () -> service.createSaving(request("x", "NOPE")));
    }

    @Test
    void unknownSavingIsNotFound() {
        when(savingRepository.findById("missing")).thenReturn(Optional.empty());

        assertStatus(HttpStatus.NOT_FOUND, () -> service.getSaving("missing"));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.updateSaving("missing", request("x", "PPF")));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.deleteSaving("missing"));
    }

    private static void assertStatus(HttpStatus status, Runnable call) {
        assertEquals(status, assertThrows(ResponseStatusException.class, call::run).getStatusCode());
    }

    private static FinancialCategory category(String code, DomainType domain) {
        return FinancialCategory.builder().code(code).name(code).domain(domain).build();
    }

    private static SavingRequestVO request(String name, String category) {
        return new SavingRequestVO(name, category, new BigDecimal("450000.00"), new BigDecimal("7.10"),
                LocalDate.now(), null, null, "Tax");
    }
}
