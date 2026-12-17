package com.greenboard.investman.vo.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ForgotPasswordRequestVO(@NotBlank @Email @Size(max = 150) String email) {
}
