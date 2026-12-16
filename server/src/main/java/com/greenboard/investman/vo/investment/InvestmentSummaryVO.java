package com.greenboard.investman.vo.investment;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvestmentSummaryVO {
    private BigDecimal totalInvested;
    private BigDecimal currentPortfolioValue;
    private BigDecimal unrealizedProfitLoss;
    private BigDecimal unrealizedProfitLossPercentage;
    private BigDecimal realizedProfitLoss;
    private BigDecimal realizedProfitLossPercentage;
    private BigDecimal totalReturn;
    private BigDecimal totalReturnPercentage;
    private int totalHoldingsCount;
    private int activeHoldingsCount;
    private int soldHoldingsCount;
}
