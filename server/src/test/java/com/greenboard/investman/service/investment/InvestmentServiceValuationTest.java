package com.greenboard.investman.service.investment;

import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.investment.Investment;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.investment.InvestmentRepository;
import com.greenboard.investman.service.cashflow.CashTransactionService;
import com.greenboard.investman.service.investment.impl.InvestmentServiceImpl;
import com.greenboard.investman.service.tag.TagService;
import com.greenboard.investman.vo.cashflow.CashTransactionRequestVO;
import com.greenboard.investman.vo.investment.HoldingVO;
import com.greenboard.investman.vo.investment.InvestmentRequestVO;
import com.greenboard.investman.vo.investment.InvestmentSummaryVO;
import com.greenboard.investman.vo.investment.MarkSoldRequestVO;
import com.greenboard.investman.vo.investment.UpdatePercentageRequestVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvestmentServiceValuationTest {

    private static final FinancialCategory STOCKS = FinancialCategory.builder()
            .code("STOCKS").name("Stocks").domain(DomainType.INVESTMENT).build();

    @Mock private InvestmentRepository investmentRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) private FinancialCategoryRepository categoryRepository;
    @Mock private TagService tagService;
    @Mock private CashTransactionService cashTransactionService;

    private InvestmentService investmentService;

    @BeforeEach
    void setUp() {
        investmentService = new InvestmentServiceImpl(investmentRepository, categoryRepository, tagService, cashTransactionService);
    }

    @Test
    void currentValueAppliesPercentChange() {
        assertAmount("120000", held("100000", "20").currentValue());
        assertAmount("85000", held("100000", "-15").currentValue());
        assertAmount("100000", held("100000", "0").currentValue());
        assertAmount("33.34", held("33.333", "0.01").currentValue());
    }

    @Test
    void createReturnsCurrentValueAndGain() {
        when(categoryRepository.findByCodeAndDomain("STOCKS", DomainType.INVESTMENT)).thenReturn(Optional.of(STOCKS));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));

        HoldingVO result = investmentService.createInvestment(InvestmentRequestVO.builder()
                .assetName("Nifty Index").categoryCode("STOCKS").buyingPrice(bd("100000")).quantity(bd("10"))
                .percentChange(bd("15")).tags("Index").build());

        assertFalse(result.sold());
        assertAmount("10000", result.unitPrice());
        assertAmount("115000", result.currentValue());
        assertAmount("15000", result.gain());
        assertAmount("15", result.gainPercentage());
        verify(tagService).ensureTagsExist("Index", "INVESTMENT");
    }

    @Test
    void updatePercentageRevaluesHolding() {
        Investment existing = held("20000", "0");
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(existing));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));

        HoldingVO updated = investmentService.updateCurrentPercentage("inv",
                UpdatePercentageRequestVO.builder().percentChange(bd("25")).build());

        assertAmount("25000", updated.currentValue());
        assertAmount("5000", updated.gain());
    }

    @Test
    void editKeepsSoldStateAndAddsNoEntry() {
        Investment sold = sold("40000", "50000");
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(sold));
        when(categoryRepository.findByCodeAndDomain("STOCKS", DomainType.INVESTMENT)).thenReturn(Optional.of(STOCKS));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));

        HoldingVO result = investmentService.updateInvestment("inv", InvestmentRequestVO.builder()
                .assetName("Renamed").categoryCode("STOCKS").buyingPrice(bd("45000")).build());

        assertTrue(result.sold());
        assertAmount("50000", result.sellingPrice());
        assertAmount("5000", result.gain());
        verify(cashTransactionService, never()).createTransaction(any());
    }

    @Test
    void summaryForHeldAndSoldMix() {
        when(investmentRepository.findAll()).thenReturn(List.of(held("100000", "10"), sold("50000", "60000")));

        InvestmentSummaryVO summary = investmentService.getInvestmentSummary();

        assertAmount("100000", summary.getTotalInvested());
        assertAmount("110000", summary.getCurrentPortfolioValue());
        assertAmount("10000", summary.getUnrealizedProfitLoss());
        assertAmount("10", summary.getUnrealizedProfitLossPercentage());
        assertAmount("10000", summary.getRealizedProfitLoss());
        assertAmount("20", summary.getRealizedProfitLossPercentage());
        assertAmount("20000", summary.getTotalReturn());
        assertAmount("13.33", summary.getTotalReturnPercentage());
        assertEquals(2, summary.getTotalHoldingsCount());
        assertEquals(1, summary.getActiveHoldingsCount());
        assertEquals(1, summary.getSoldHoldingsCount());
    }

    @Test
    void summaryWithLosses() {
        when(investmentRepository.findAll()).thenReturn(List.of(held("100000", "-20"), sold("50000", "40000")));

        InvestmentSummaryVO summary = investmentService.getInvestmentSummary();

        assertAmount("80000", summary.getCurrentPortfolioValue());
        assertAmount("-20000", summary.getUnrealizedProfitLoss());
        assertAmount("-10000", summary.getRealizedProfitLoss());
        assertAmount("-30000", summary.getTotalReturn());
        assertAmount("-20", summary.getTotalReturnPercentage());
    }

    @Test
    void summaryWithNoInvestmentsIsZero() {
        when(investmentRepository.findAll()).thenReturn(List.of());

        InvestmentSummaryVO summary = investmentService.getInvestmentSummary();

        assertAmount("0", summary.getTotalInvested());
        assertAmount("0", summary.getCurrentPortfolioValue());
        assertAmount("0", summary.getUnrealizedProfitLossPercentage());
        assertAmount("0", summary.getRealizedProfitLossPercentage());
        assertAmount("0", summary.getTotalReturn());
        assertAmount("0", summary.getTotalReturnPercentage());
        assertEquals(0, summary.getTotalHoldingsCount());
    }

    @Test
    void saleAtGainAddsOneCapitalGainsEntry() {
        Investment holding = held("40000", "0");
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(holding));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));

        HoldingVO result = investmentService.markAsSold("inv", sale("50000"));

        ArgumentCaptor<CashTransactionRequestVO> entry = ArgumentCaptor.forClass(CashTransactionRequestVO.class);
        verify(cashTransactionService).createTransaction(entry.capture());
        assertAmount("10000", entry.getValue().getAmount());
        assertEquals("CAPITAL_GAINS", entry.getValue().getCategoryCode());
        assertTrue(result.sold());
        assertNull(result.currentValue());
        assertAmount("10000", result.gain());
        assertAmount("25", result.gainPercentage());
    }

    @Test
    void saleAtLossAddsNoEntry() {
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(held("40000", "0")));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));

        HoldingVO result = investmentService.markAsSold("inv", sale("30000"));

        verify(cashTransactionService, never()).createTransaction(any());
        assertAmount("-10000", result.gain());
    }

    @Test
    void sellingTwiceIsAConflict() {
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(sold("40000", "50000")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> investmentService.markAsSold("inv", sale("60000")));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(cashTransactionService, never()).createTransaction(any());
        verify(investmentRepository, never()).save(any());
    }

    @Test
    void failedEntryFailsTheSale() {
        when(investmentRepository.findById("inv")).thenReturn(Optional.of(held("40000", "0")));
        when(investmentRepository.save(any(Investment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(cashTransactionService.createTransaction(any())).thenThrow(new IllegalStateException("db down"));

        assertThrows(IllegalStateException.class, () -> investmentService.markAsSold("inv", sale("50000")));
    }

    private static Investment held(String cost, String pct) {
        return Investment.builder().id("inv").assetName("A").category(STOCKS).buyingPrice(bd(cost))
                .percentChange(bd(pct)).investmentDate(LocalDateTime.now().minusDays(30)).build();
    }

    private static Investment sold(String cost, String proceeds) {
        Investment inv = held(cost, "0");
        inv.setSold(true);
        inv.setSellingPrice(bd(proceeds));
        inv.setSoldDate(LocalDateTime.now());
        return inv;
    }

    private static MarkSoldRequestVO sale(String price) {
        MarkSoldRequestVO request = new MarkSoldRequestVO();
        request.setSellingPrice(bd(price));
        return request;
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }
}
