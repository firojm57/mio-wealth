package com.greenboard.investman.vo.investment;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.greenboard.investman.config.FlexibleLocalDateTimeDeserializer;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvestmentRequestVO {

    @NotBlank(message = "assetName is required")
    private String assetName;

    @NotBlank(message = "categoryCode is required")
    private String categoryCode;

    @NotNull(message = "buyingPrice is required")
    @Positive(message = "buyingPrice must be positive")
    private BigDecimal buyingPrice;

    private BigDecimal quantity;
    private BigDecimal unitPrice;

    @JsonDeserialize(using = FlexibleLocalDateTimeDeserializer.class)
    private LocalDateTime investmentDate;

    @JsonProperty("isSold")
    private Boolean isSold;

    @JsonProperty("sold")
    public void setSold(Boolean sold) {
        if (this.isSold == null) {
            this.isSold = sold;
        }
    }

    private BigDecimal sellingPrice;

    @JsonDeserialize(using = FlexibleLocalDateTimeDeserializer.class)
    private LocalDateTime soldDate;

    private String remarks;
    private String tags;
    private BigDecimal percentChange;
    private BigDecimal currentPercentageChange;

    public BigDecimal getEffectivePercentChange() {
        if (this.percentChange != null && this.percentChange.signum() != 0) {
            return this.percentChange;
        }
        if (this.currentPercentageChange != null && this.currentPercentageChange.signum() != 0) {
            return this.currentPercentageChange;
        }
        if (this.percentChange != null) {
            return this.percentChange;
        }
        if (this.currentPercentageChange != null) {
            return this.currentPercentageChange;
        }
        return BigDecimal.ZERO;
    }
}
