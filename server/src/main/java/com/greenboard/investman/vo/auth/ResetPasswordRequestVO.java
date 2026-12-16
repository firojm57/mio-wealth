package com.greenboard.investman.vo.auth;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequestVO(
        @NotBlank @Size(max = 100) String token,
        @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters")
        @JsonDeserialize(using = StringDeserializer.class) String password) {
}
