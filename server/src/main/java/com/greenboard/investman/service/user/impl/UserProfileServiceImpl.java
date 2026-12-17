package com.greenboard.investman.service.user.impl;

import com.greenboard.investman.model.user.User;
import com.greenboard.investman.model.user.UserProfile;
import com.greenboard.investman.repository.user.UserProfileRepository;
import com.greenboard.investman.repository.user.UserRepository;
import com.greenboard.investman.service.auth.AuthService;
import com.greenboard.investman.service.user.UserProfileService;
import com.greenboard.investman.util.convertor.UserModelConvertor;
import com.greenboard.investman.vo.user.UserProfileUpdateVO;
import com.greenboard.investman.vo.user.UserProfileVO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;

    public UserProfileServiceImpl(UserProfileRepository profileRepository, UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileVO getUserProfileByUserId(String userId) {
        UserProfile profile = profileRepository.findTopByOrderByIdAsc().orElse(null);
        return UserModelConvertor.toUserProfileVO(profile);
    }

    @Override
    @Transactional
    public UserProfileVO updateProfile(String userId, UserProfileUpdateVO update) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        userRepository.findByEmailIgnoreCase(update.email())
                .filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, AuthService.EMAIL_TAKEN);
                });
        UserProfile profile = profileRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found"));
        profile.setFirstName(update.firstName());
        profile.setMiddleName(update.middleName());
        profile.setLastName(update.lastName());
        profile.setEmail(update.email());
        profile.setMobile(update.mobile());
        user.setEmail(update.email());
        return UserModelConvertor.toUserProfileVO(profile);
    }
}
