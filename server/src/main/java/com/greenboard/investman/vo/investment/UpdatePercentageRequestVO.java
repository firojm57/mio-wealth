package com.greenboard.investman.vo.investment;

import java.math.BigDecimal;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePercentageRequestVO {

    private BigDecimal percentChange;
    private BigDecimal currentPercentageChange;

    public BigDecimal getEffectivePercentChange() {
        if (this.percentChange != null) return this.percentChange;
        if (this.currentPercentageChange != null) return this.currentPercentageChange;
        return BigDecimal.ZERO;
    }
}
