package com.greenboard.investman.vo.saving;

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
        @NotBlank(message = "name is required") @Size(max = 150, message = "name must be at most 150 characters") String name,
        @NotBlank(message = "categoryCode is required") String categoryCode,
        @NotNull(message = "amount is required")
        @DecimalMin(value = "0", message = "amount must not be negative")
        @DecimalMax(value = "9999999999999.99", message = "amount is too large") BigDecimal amount,
        @DecimalMin(value = "0", message = "interestRate must be between 0 and 100")
        @DecimalMax(value = "100", message = "interestRate must be between 0 and 100") BigDecimal interestRate,
        @NotNull(message = "savingDate is required") @PastOrPresent(message = "savingDate must not be in the future") LocalDate savingDate,
        LocalDate maturityDate,
        @Size(max = 255, message = "remarks must be at most 255 characters") String remarks,
        @Size(max = 255, message = "tags must be at most 255 characters") String tags) {
}
