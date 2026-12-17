package com.greenboard.investman.vo.user;

import jakarta.validation.constraints.NotBlank;

/** The password, typed again to confirm the account should be deleted. */
public record DeleteAccountRequestVO(@NotBlank String password) {
}
