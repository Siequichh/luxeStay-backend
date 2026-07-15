package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.profile.ChangePasswordRequest;
import com.luxeStay.utp.application.dto.profile.UpdateProfileRequest;
import com.luxeStay.utp.application.dto.profile.UserProfileResponse;
import com.luxeStay.utp.domain.entity.User;

public interface UserService {
    UserProfileResponse getProfile(User user);
    UserProfileResponse updateProfile(User user, UpdateProfileRequest req);
    void changePassword(User user, ChangePasswordRequest req);
}
