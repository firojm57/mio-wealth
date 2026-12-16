package com.greenboard.investman.vo.category;

import com.greenboard.investman.model.common.DomainType;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CategoryRequestVO {

    @NotBlank
    @Pattern(regexp = "^[A-Z0-9_]{2,50}$", message = "must be 2 to 50 capital letters, digits or underscores")
    private String code;

    @NotBlank @Size(max = 100)
    private String name;

    @NotNull
    private DomainType domain;

    @Size(max = 255)
    private String description;
}
