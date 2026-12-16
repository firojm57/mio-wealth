package com.greenboard.investman.vo.saving;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A saving account as a client sends it; unknown fields such as an account number are ignored. */
public record SavingRequestVO(
        @NotBlank @Size(max = 150) String name,
        @NotBlank String categoryCode,
        @NotNull @PositiveOrZero @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 2) BigDecimal interestRate,
        @NotNull @PastOrPresent LocalDate savingDate,
        LocalDate maturityDate,
        @Size(max = 255) String remarks,
        @Size(max = 255) String tags) {
}
