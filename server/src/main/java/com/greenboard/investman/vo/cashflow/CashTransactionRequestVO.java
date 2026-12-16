package com.greenboard.investman.vo.cashflow;

import com.greenboard.investman.model.cashflow.TransactionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CashTransactionRequestVO {

    @NotNull
    private TransactionType transactionType;

    @NotBlank @Size(max = 150)
    private String title;

    @NotNull
    @Positive @Digits(integer = 13, fraction = 2)
    private BigDecimal amount;

    @NotNull @PastOrPresent
    private LocalDate transactionDate;

    @NotBlank
    private String categoryCode;

    private LocalDate periodStart;
    private LocalDate periodEnd;

    @Size(max = 500)
    private String remarks;

    @Size(max = 255)
    private String tags;

    @Valid
    private TransferDetailVO transferDetail;

    @Valid
    private TaxProfileVO taxProfile;
}
