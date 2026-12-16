package com.greenboard.investman.vo.tag;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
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
public class TagRequestVO {

    @NotBlank @Size(max = 50)
    private String name;

    @Size(max = 30)
    private String domain;
}
