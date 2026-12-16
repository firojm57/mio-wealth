package com.greenboard.investman.service.balance.impl;

import com.greenboard.investman.service.balance.AssetService;
import com.greenboard.investman.service.balance.LiabilityService;
import com.greenboard.investman.service.balance.PortfolioService;
import com.greenboard.investman.vo.balance.AssetItemVO;
import com.greenboard.investman.vo.balance.BalanceMetricsVO;
import com.greenboard.investman.vo.balance.BalanceSummaryVO;
import com.greenboard.investman.vo.balance.LiabilityItemVO;
import com.greenboard.investman.vo.cashflow.CategoryAmountVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class PortfolioServiceImpl implements PortfolioService {

    private static final Logger log = LoggerFactory.getLogger(PortfolioServiceImpl.class);

    private final AssetService assetService;
    private final LiabilityService liabilityService;

    public PortfolioServiceImpl(AssetService assetService, LiabilityService liabilityService) {
        this.assetService = assetService;
        this.liabilityService = liabilityService;
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceMetricsVO getSummaryMetrics() {
        List<AssetItemVO> assets = assetService.getAssets();
        BigDecimal totalAssets = sum(assets.stream().map(AssetItemVO::getAmount));
        BigDecimal totalLiabilities = liabilityService.calculateTotalLiabilities();
        BigDecimal netWorth = totalAssets.subtract(totalLiabilities);

        log.debug("Computed balance metrics: Assets={}, Liabilities={}, NetWorth={}",
                totalAssets, totalLiabilities, netWorth);

        return BalanceMetricsVO.builder()
                .totalAssets(totalAssets)
                .totalLiabilities(totalLiabilities)
                .netWorth(netWorth)
                .equityRatio(equityRatio(netWorth, totalAssets))
                .assetsByCategory(groupByCategory(assets))
                .build();
    }

    private static BigDecimal sum(Stream<BigDecimal> amounts) {
        return amounts.reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal equityRatio(BigDecimal netWorth, BigDecimal totalAssets) {
        return totalAssets.signum() > 0
                ? netWorth.multiply(BigDecimal.valueOf(100)).divide(totalAssets, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }

    private static List<CategoryAmountVO> groupByCategory(List<AssetItemVO> assets) {
        Map<String, List<AssetItemVO>> byCode = assets.stream()
                .collect(Collectors.groupingBy(AssetItemVO::getCategoryCode, LinkedHashMap::new, Collectors.toList()));
        return byCode.values().stream()
                .map(items -> new CategoryAmountVO(items.get(0).getCategoryCode(), items.get(0).getCategoryName(),
                        sum(items.stream().map(AssetItemVO::getAmount))))
                .sorted(Comparator.comparing(CategoryAmountVO::amount).reversed())
                .toList();
    }

    @Override
    @Deprecated
    @Transactional(readOnly = true)
    public BalanceSummaryVO getFullBalanceSummary() {
        List<AssetItemVO> assets = assetService.getAssets();
        List<LiabilityItemVO> liabilities = liabilityService.getLiabilities();

        BigDecimal totalAssets = sum(assets.stream().map(AssetItemVO::getAmount));
        BigDecimal totalLiabilities = sum(liabilities.stream().map(LiabilityItemVO::getAmount));
        BigDecimal netWorth = totalAssets.subtract(totalLiabilities);
        BigDecimal equityRatio = equityRatio(netWorth, totalAssets);

        return BalanceSummaryVO.builder()
                .totalAssets(totalAssets)
                .totalLiabilities(totalLiabilities)
                .netWorth(netWorth)
                .equityRatio(equityRatio)
                .assets(assets)
                .liabilities(liabilities)
                .build();
    }
}
