package com.greenboard.investman.vo.user;

import com.greenboard.investman.vo.balance.LiabilityItemVO;
import com.greenboard.investman.vo.cashflow.CashTransactionResponseVO;
import com.greenboard.investman.vo.category.CategoryVO;
import com.greenboard.investman.vo.investment.HoldingVO;
import com.greenboard.investman.vo.saving.SavingVO;

import java.time.Instant;
import java.util.List;

/** Everything one user has, in the same shapes the API returns. */
public record AccountExportVO(
        Instant exportedAt,
        String userId,
        UserProfileVO profile,
        List<HoldingVO> investments,
        List<SavingVO> savings,
        List<LiabilityItemVO> debts,
        List<CashTransactionResponseVO> transactions,
        List<CategoryVO> categories) {
}
