package com.greenboard.investman.vo.saving;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One saving account as the API returns it. */
public record SavingVO(
        String id,
        String name,
        String categoryCode,
        String categoryName,
        BigDecimal amount,
        BigDecimal interestRate,
        LocalDate savingDate,
        LocalDate maturityDate,
        String remarks,
        String tags) {
}
