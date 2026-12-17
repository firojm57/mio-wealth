package com.greenboard.investman.vo.investment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePercentageRequestVO {

    @NotNull @DecimalMin("-100") @DecimalMax("100000") @Digits(integer = 6, fraction = 2)
    private BigDecimal percentChange;
}
