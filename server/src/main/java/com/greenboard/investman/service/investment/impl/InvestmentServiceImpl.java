package com.greenboard.investman.service.investment.impl;

import com.greenboard.investman.model.common.DomainType;
import com.greenboard.investman.model.category.FinancialCategory;
import com.greenboard.investman.model.cashflow.TaxHead;
import com.greenboard.investman.model.cashflow.TransactionType;
import com.greenboard.investman.model.investment.Investment;
import com.greenboard.investman.repository.category.FinancialCategoryRepository;
import com.greenboard.investman.repository.investment.InvestmentRepository;
import com.greenboard.investman.service.cashflow.CashTransactionService;
import com.greenboard.investman.service.investment.InvestmentService;
import com.greenboard.investman.service.tag.TagService;
import com.greenboard.investman.vo.cashflow.CashTransactionRequestVO;
import com.greenboard.investman.vo.cashflow.TaxProfileVO;
import com.greenboard.investman.vo.investment.InvestmentRequestVO;
import com.greenboard.investman.vo.investment.InvestmentSummaryVO;
import com.greenboard.investman.vo.investment.HoldingVO;
import com.greenboard.investman.vo.investment.MarkSoldRequestVO;
import com.greenboard.investman.vo.investment.UpdatePercentageRequestVO;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class InvestmentServiceImpl implements InvestmentService {

    private static final Logger log = LoggerFactory.getLogger(InvestmentServiceImpl.class);

    private final InvestmentRepository investmentRepository;
    private final FinancialCategoryRepository categoryRepository;
    private final TagService tagService;
    private final CashTransactionService cashTransactionService;

    public InvestmentServiceImpl(InvestmentRepository investmentRepository,
                                 FinancialCategoryRepository categoryRepository,
                                 TagService tagService,
                                 CashTransactionService cashTransactionService) {
        this.investmentRepository = investmentRepository;
        this.categoryRepository = categoryRepository;
        this.tagService = tagService;
        this.cashTransactionService = cashTransactionService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoldingVO> getInvestments() {
        return investmentRepository.findAllByOrderByInvestmentDateDesc().stream().map(InvestmentServiceImpl::toHolding).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HoldingVO getInvestmentById(String id) {
        Investment investment = investmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found: " + id));
        return toHolding(investment);
    }

    @Override
    @Transactional
    public HoldingVO createInvestment(InvestmentRequestVO request) {
        FinancialCategory category = categoryRepository.require(request.getCategoryCode(), DomainType.INVESTMENT);

        BigDecimal quantity = quantityOf(request);
        BigDecimal unitPrice = unitPriceOf(request, quantity);

        Investment investment = Investment.builder()
                .assetName(request.getAssetName())
                .category(category)
                .buyingPrice(request.getBuyingPrice())
                .quantity(quantity)
                .unitPrice(unitPrice)
                .investmentDate(request.getInvestmentDate() != null ? request.getInvestmentDate() : LocalDateTime.now())
                .percentChange(request.getPercentChange() != null ? request.getPercentChange() : BigDecimal.ZERO)
                .remarks(request.getRemarks())
                .tags(request.getTags())
                .build();

        Investment saved = investmentRepository.save(investment);
        log.info("Saved investment #{} ({}, buyingPrice: {})", saved.getId(), saved.getAssetName(), saved.getBuyingPrice());

        if (StringUtils.isNotBlank(request.getTags())) {
            tagService.ensureTagsExist(request.getTags(), "INVESTMENT");
        }

        return toHolding(saved);
    }

    @Override
    @Transactional
    public HoldingVO updateInvestment(String id, InvestmentRequestVO request) {
        Investment investment = investmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found: " + id));

        FinancialCategory category = categoryRepository.require(request.getCategoryCode(), DomainType.INVESTMENT);

        BigDecimal quantity = quantityOf(request);
        BigDecimal unitPrice = unitPriceOf(request, quantity);

        investment.setAssetName(request.getAssetName());
        investment.setCategory(category);
        investment.setBuyingPrice(request.getBuyingPrice());
        investment.setQuantity(quantity);
        investment.setUnitPrice(unitPrice);
        if (request.getInvestmentDate() != null) {
            investment.setInvestmentDate(request.getInvestmentDate());
        }
        if (request.getPercentChange() != null) {
            investment.setPercentChange(request.getPercentChange());
        }
        investment.setRemarks(request.getRemarks());
        investment.setTags(request.getTags());

        Investment updated = investmentRepository.save(investment);
        log.info("Updated investment #{} ({})", updated.getId(), updated.getAssetName());

        if (StringUtils.isNotBlank(request.getTags())) {
            tagService.ensureTagsExist(request.getTags(), "INVESTMENT");
        }

        return toHolding(updated);
    }

    @Override
    @Transactional
    public void deleteInvestment(String id) {
        if (!investmentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found: " + id);
        }
        investmentRepository.deleteById(id);
        log.info("Deleted investment #{}", id);
    }

    @Override
    @Transactional
    public HoldingVO markAsSold(String id, MarkSoldRequestVO request) {
        Investment investment = investmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found: " + id));
        if (investment.isSold()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Investment is already sold");
        }

        LocalDateTime soldDate = request.getSoldDate() != null ? request.getSoldDate() : LocalDateTime.now();
        if (soldDate.isBefore(investment.getInvestmentDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "soldDate must not be before the investment date");
        }
        investment.setSold(true);
        investment.setSellingPrice(request.getSellingPrice());
        investment.setSoldDate(soldDate);
        Investment updated = investmentRepository.save(investment);
        log.info("Marked investment #{} as sold (sellingPrice: {})", updated.getId(), updated.getSellingPrice());

        BigDecimal gain = request.getSellingPrice().subtract(investment.getBuyingPrice());
        if (gain.signum() > 0) {
            boolean longTerm = ChronoUnit.DAYS.between(investment.getInvestmentDate(), soldDate) >= 365;
            cashTransactionService.createTransaction(CashTransactionRequestVO.builder()
                    .transactionType(TransactionType.INCOME)
                    .title("Realized Profit: " + investment.getAssetName())
                    .amount(gain)
                    .transactionDate(soldDate.toLocalDate())
                    .categoryCode("CAPITAL_GAINS")
                    .periodStart(investment.getInvestmentDate().toLocalDate())
                    .periodEnd(soldDate.toLocalDate())
                    .taxProfile(TaxProfileVO.builder()
                            .taxHead(longTerm ? TaxHead.CAPITAL_GAINS_LTCG : TaxHead.CAPITAL_GAINS_STCG)
                            .isTaxable(true)
                            .build())
                    .remarks("Automated entry on sale of " + investment.getAssetName())
                    .build());
        }
        return toHolding(updated);
    }

    @Override
    @Transactional
    public HoldingVO updateCurrentPercentage(String id, UpdatePercentageRequestVO request) {
        Investment investment = investmentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Investment not found: " + id));

        BigDecimal pct = request.getPercentChange();
        investment.setPercentChange(pct);

        Investment updated = investmentRepository.save(investment);
        log.info("Updated % change for investment #{} ({}) to {}%", updated.getId(), updated.getAssetName(), pct);

        return toHolding(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public InvestmentSummaryVO getInvestmentSummary() {
        List<Investment> investments = investmentRepository.findAll();
        BigDecimal heldCost = BigDecimal.ZERO, heldValue = BigDecimal.ZERO;
        BigDecimal soldCost = BigDecimal.ZERO, soldProceeds = BigDecimal.ZERO;
        int soldCount = 0;

        for (Investment inv : investments) {
            if (inv.isSold()) {
                soldCount++;
                soldCost = soldCost.add(inv.getBuyingPrice());
                soldProceeds = soldProceeds.add(inv.getSellingPrice());
            } else {
                heldCost = heldCost.add(inv.getBuyingPrice());
                heldValue = heldValue.add(inv.currentValue());
            }
        }

        BigDecimal unrealized = heldValue.subtract(heldCost);
        BigDecimal realized = soldProceeds.subtract(soldCost);
        BigDecimal totalReturn = unrealized.add(realized);

        return InvestmentSummaryVO.builder()
                .totalInvested(heldCost)
                .currentPortfolioValue(heldValue)
                .unrealizedProfitLoss(unrealized)
                .unrealizedProfitLossPercentage(percent(unrealized, heldCost))
                .realizedProfitLoss(realized)
                .realizedProfitLossPercentage(percent(realized, soldCost))
                .totalReturn(totalReturn)
                .totalReturnPercentage(percent(totalReturn, heldCost.add(soldCost)))
                .totalHoldingsCount(investments.size())
                .activeHoldingsCount(investments.size() - soldCount)
                .soldHoldingsCount(soldCount)
                .build();
    }

    /** part / whole x 100 to 2 places; 0 when whole is 0. */
    private static BigDecimal percent(BigDecimal part, BigDecimal whole) {
        return whole.signum() == 0 ? BigDecimal.ZERO
                : part.multiply(BigDecimal.valueOf(100)).divide(whole, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal quantityOf(InvestmentRequestVO request) {
        return request.getQuantity() != null ? request.getQuantity() : BigDecimal.ONE;
    }

    private static BigDecimal unitPriceOf(InvestmentRequestVO request, BigDecimal quantity) {
        return request.getUnitPrice() != null
                ? request.getUnitPrice()
                : request.getBuyingPrice().divide(quantity, 4, RoundingMode.HALF_UP);
    }

    private static HoldingVO toHolding(Investment inv) {
        BigDecimal currentValue = inv.isSold() ? null : inv.currentValue();
        BigDecimal gain = (inv.isSold() ? inv.getSellingPrice() : currentValue).subtract(inv.getBuyingPrice());
        FinancialCategory category = inv.getCategory();
        return new HoldingVO(inv.getId(), inv.getAssetName(), category.getCode(), category.getName(),
                inv.getQuantity(), inv.getUnitPrice(), inv.getBuyingPrice(), inv.getPercentChange(), inv.getInvestmentDate(),
                inv.isSold(), inv.getSellingPrice(), inv.getSoldDate(), currentValue, gain, percent(gain, inv.getBuyingPrice()),
                inv.getRemarks(), inv.getTags());
    }
}
