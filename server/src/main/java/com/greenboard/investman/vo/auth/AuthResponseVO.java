package com.greenboard.investman.vo.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.greenboard.investman.vo.user.UserProfileVO;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponseVO {
    /** Goes to the browser only in the HttpOnly session cookie, never in the body. */
    @JsonIgnore
    private final String token;
    private final String userId;
    private final UserProfileVO userProfile;
}
