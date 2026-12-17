package com.greenboard.investman.vo.auth;

import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AuthRequestVO {
    @NotBlank
    private String userId;

    @NotBlank
    @JsonDeserialize(using = StringDeserializer.class)
    private String password;
}
