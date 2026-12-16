package com.greenboard.investman.vo.balance;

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
    private double totalAssets;
    private double totalLiabilities;
    private double netWorth;
    private double equityRatio;
    private List<CategoryAmountVO> assetsByCategory;
}
