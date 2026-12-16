package com.greenboard.investman.vo.investment;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvestmentRequestVO {

    @NotBlank @Size(max = 150)
    private String assetName;

    @NotBlank
    private String categoryCode;

    @NotNull @Positive @Digits(integer = 13, fraction = 2)
    private BigDecimal buyingPrice;

    /** Defaults to 1 when omitted. */
    @Positive @Digits(integer = 12, fraction = 8)
    private BigDecimal quantity;

    /** Defaults to buyingPrice ÷ quantity when omitted. */
    @Positive @Digits(integer = 15, fraction = 4)
    private BigDecimal unitPrice;

    @PastOrPresent
    private LocalDateTime investmentDate;

    @Size(max = 255)
    private String remarks;

    @Size(max = 255)
    private String tags;

    @DecimalMin("-100") @DecimalMax("100000") @Digits(integer = 6, fraction = 2)
    private BigDecimal percentChange;
}
