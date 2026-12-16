package com.greenboard.investman.vo.balance;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** @deprecated fat response of GET /balance; use {@link BalanceMetricsVO}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Deprecated
public class BalanceSummaryVO {
    private BigDecimal totalAssets;
    private BigDecimal totalLiabilities;
    private BigDecimal netWorth;
    private BigDecimal equityRatio;
    private List<AssetItemVO> assets;
    private List<LiabilityItemVO> liabilities;
}
