package com.greenboard.investman.vo.balance;

import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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
public class LiabilityRequestVO {

    @NotBlank @Size(max = 150)
    private String name;

    @NotBlank
    private String categoryCode;

    @NotNull
    @Positive @Digits(integer = 13, fraction = 2)
    private BigDecimal amount;

    @NotNull
    @PositiveOrZero
    @DecimalMax("100") @Digits(integer = 3, fraction = 2)
    private BigDecimal interestRate;

    @Size(max = 255)
    private String remarks;

    @Size(max = 255)
    private String tags;
}
