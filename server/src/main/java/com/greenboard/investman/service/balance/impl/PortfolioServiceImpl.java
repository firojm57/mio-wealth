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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
        double totalAssets = assets.stream().mapToDouble(AssetItemVO::getAmount).sum();
        double totalLiabilities = liabilityService.calculateTotalLiabilities();
        double netWorth = totalAssets - totalLiabilities;
        double equityRatio = totalAssets > 0 ? (netWorth / totalAssets) * 100.0 : 0.0;

        log.debug("Computed balance metrics: Assets={}, Liabilities={}, NetWorth={}",
                totalAssets, totalLiabilities, netWorth);

        return BalanceMetricsVO.builder()
                .totalAssets(totalAssets)
                .totalLiabilities(totalLiabilities)
                .netWorth(netWorth)
                .equityRatio(equityRatio)
                .assetsByCategory(groupByCategory(assets))
                .build();
    }

    private static List<CategoryAmountVO> groupByCategory(List<AssetItemVO> assets) {
        Map<String, List<AssetItemVO>> byCode = assets.stream()
                .collect(Collectors.groupingBy(AssetItemVO::getCategoryCode, LinkedHashMap::new, Collectors.toList()));
        return byCode.values().stream()
                .map(items -> new CategoryAmountVO(items.get(0).getCategoryCode(), items.get(0).getCategoryName(),
                        BigDecimal.valueOf(items.stream().mapToDouble(AssetItemVO::getAmount).sum())))
                .sorted(Comparator.comparing(CategoryAmountVO::amount).reversed())
                .toList();
    }

    @Override
    @Deprecated
    @Transactional(readOnly = true)
    public BalanceSummaryVO getFullBalanceSummary() {
        List<AssetItemVO> assets = assetService.getAssets();
        List<LiabilityItemVO> liabilities = liabilityService.getLiabilities();

        double totalAssets = assets.stream().mapToDouble(AssetItemVO::getAmount).sum();
        double totalLiabilities = liabilities.stream().mapToDouble(LiabilityItemVO::getAmount).sum();
        double netWorth = totalAssets - totalLiabilities;
        double equityRatio = totalAssets > 0 ? (netWorth / totalAssets) * 100.0 : 0.0;

        log.debug("Computed full balance summary: Assets count={}, Liabilities count={}",
                assets.size(), liabilities.size());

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
