package com.greenboard.investman.vo.investment;

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** @deprecated Replaced by {@link HoldingVO}; deleted in the dead-code cleanup. */
@Deprecated
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvestmentVO {
    private String id;
    private String name;
    private String domain; // "INVESTMENT"
    private String categoryCode;
    private String categoryName;
    private BigDecimal buyingPrice;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private LocalDateTime investmentDate;

    @JsonProperty("isSold")
    private boolean isSold;

    @JsonProperty("isSold")
    public boolean isSold() {
        return this.isSold;
    }

    @JsonProperty("sold")
    public boolean getSold() {
        return this.isSold;
    }

    private BigDecimal sellingPrice;
    private LocalDateTime soldDate;
    private BigDecimal profitLoss;
    private BigDecimal returnPercentage;
    private BigDecimal percentChange;
    private BigDecimal currentPercentageChange;
    private BigDecimal currentValue;
    private BigDecimal unrealizedProfitLoss;
    private BigDecimal allocationPercentage;
    private String remarks;
    private String tags;

    public BigDecimal getAmount() {
        return this.buyingPrice;
    }

    public String getSymbol() {
        return this.categoryCode != null ? this.categoryCode : this.name;
    }
}
