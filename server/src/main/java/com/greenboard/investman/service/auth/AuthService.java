package com.greenboard.investman.service.auth;

import com.greenboard.investman.vo.auth.AuthRequestVO;
import com.greenboard.investman.vo.auth.AuthResponseVO;
import com.greenboard.investman.vo.auth.UserRegisterVO;
import com.greenboard.investman.vo.common.StatusVO;

public interface AuthService {
    String EMAIL_TAKEN = "That e-mail is already used by another account.";

    AuthResponseVO login(AuthRequestVO request, String clientIp);
    StatusVO register(UserRegisterVO request, String clientIp);
}
