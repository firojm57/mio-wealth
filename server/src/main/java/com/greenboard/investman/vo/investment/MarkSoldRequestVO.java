package com.greenboard.investman.vo.investment;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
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
public class MarkSoldRequestVO {

    @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 2)
    private BigDecimal sellingPrice;

    /** Defaults to now; must not be before the investment date. */
    @PastOrPresent
    private LocalDateTime soldDate;
}
