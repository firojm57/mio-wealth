package com.greenboard.investman.vo.balance;

import java.math.BigDecimal;
import com.greenboard.investman.vo.cashflow.CategoryAmountVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BalanceMetricsVO {
    private BigDecimal totalAssets;
    private BigDecimal totalLiabilities;
    private BigDecimal netWorth;
    private BigDecimal equityRatio;
    private List<CategoryAmountVO> assetsByCategory;
}
