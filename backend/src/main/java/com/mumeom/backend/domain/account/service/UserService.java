package com.mumeom.backend.domain.account.service;

import com.mumeom.backend.domain.account.dto.UpdateProfileRequest;
import com.mumeom.backend.domain.account.entity.User;

public interface UserService {

    User getActiveUser(String userId);

    void updateProfile(String userId, UpdateProfileRequest request);

    void withdraw(String userId);
}
