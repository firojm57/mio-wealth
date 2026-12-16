package com.greenboard.investman.vo.balance;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetItemVO {
    private String id;
    private String name;
    private String symbol;
    private String domain; // "INVESTMENT" or "SAVING"
    private String categoryCode;
    private String categoryName;
    private BigDecimal amount;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private String tags;
    private LocalDateTime date;
}
