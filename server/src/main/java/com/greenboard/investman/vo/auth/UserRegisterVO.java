package com.greenboard.investman.vo.auth;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.deser.jdk.StringDeserializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UserRegisterVO {
    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9._-]{4,30}$", message = "must be 4 to 30 letters, digits, dots, underscores or hyphens")
    private String userId;

    @NotBlank
    @Size(min = 8, max = 72, message = "must be 8 to 72 characters")
    @JsonDeserialize(using = StringDeserializer.class)
    private String password;

    @NotBlank @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String middleName;

    @NotBlank @Size(max = 100)
    private String lastName;

    @NotBlank @Email @Size(max = 150)
    private String email;

    @Size(max = 30)
    private String mobile;

    /** The sign-up box "I agree to the Terms of use and have read the Privacy notice"; missing counts as not ticked. */
    @AssertTrue(message = "you must accept the terms to create an account")
    private boolean consent;
}
