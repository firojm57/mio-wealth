package com.greenboard.investman.service.user;

import com.greenboard.investman.vo.user.UserProfileUpdateVO;
import com.greenboard.investman.vo.user.UserProfileVO;

public interface UserProfileService {
    UserProfileVO getUserProfileByUserId(String userId);

    /** Saves corrected details; the e-mail also becomes the sign-in record's reset address and must be unused. */
    UserProfileVO updateProfile(String userId, UserProfileUpdateVO update);
}
