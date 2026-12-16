package com.greenboard.investman.vo.investment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One investment as the API returns it. {@code currentValue} is set only while held;
 * {@code gain} is unrealized while held and realized once sold.
 */
public record HoldingVO(
        String id,
        String name,
        String categoryCode,
        String categoryName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal buyingPrice,
        BigDecimal percentChange,
        LocalDateTime investmentDate,
        boolean sold,
        BigDecimal sellingPrice,
        LocalDateTime soldDate,
        BigDecimal currentValue,
        BigDecimal gain,
        BigDecimal gainPercentage,
        String remarks,
        String tags) {
}
