package com.greenboard.investman.model.investment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import com.greenboard.investman.model.category.FinancialCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "investment")
public class Investment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "asset_name", length = 150, nullable = false)
    private String assetName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_code", nullable = false)
    private FinancialCategory category;

    @Column(name = "buying_price", nullable = false)
    private BigDecimal buyingPrice;

    @Builder.Default
    @Column(name = "quantity", nullable = false)
    private BigDecimal quantity = BigDecimal.ONE;

    @Builder.Default
    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "investment_date", nullable = false)
    private LocalDateTime investmentDate;

    @Builder.Default
    @Column(name = "is_sold", nullable = false)
    private boolean isSold = false;

    @Column(name = "selling_price")
    private BigDecimal sellingPrice;

    @Column(name = "sold_date")
    private LocalDateTime soldDate;

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "tags", length = 255)
    private String tags;

    @Builder.Default
    @Column(name = "percent_change")
    private BigDecimal percentChange = BigDecimal.ZERO;

    /** Cost x (1 + % change / 100), to the paisa. */
    public BigDecimal currentValue() {
        BigDecimal pct = percentChange != null ? percentChange : BigDecimal.ZERO;
        return buyingPrice.multiply(BigDecimal.ONE.add(pct.movePointLeft(2))).setScale(2, RoundingMode.HALF_UP);
    }
}
