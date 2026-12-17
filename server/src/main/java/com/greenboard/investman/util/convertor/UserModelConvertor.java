package com.greenboard.investman.util.convertor;

import com.greenboard.investman.model.user.UserProfile;
import com.greenboard.investman.vo.user.UserProfileVO;

public final class UserModelConvertor {

    private UserModelConvertor() {
        // Utility class
    }

    public static UserProfileVO toUserProfileVO(UserProfile profile) {
        if (profile == null) {
            return null;
        }
        return new UserProfileVO(
                profile.getFirstName(),
                profile.getMiddleName(),
                profile.getLastName(),
                profile.getEmail(),
                profile.getMobile()
        );
    }
}
