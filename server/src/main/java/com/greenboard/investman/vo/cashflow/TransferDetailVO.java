package com.greenboard.investman.vo.cashflow;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.greenboard.investman.model.cashflow.TransferKind;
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
public class TransferDetailVO {
    @Size(max = 100)
    private String source;

    @Size(max = 100)
    private String destination;

    @NotNull
    private TransferKind transferKind;
}
