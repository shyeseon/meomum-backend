package com.mumeom.backend.domain.account.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.domain.account.dto.UpdateProfileRequest;
import com.mumeom.backend.domain.account.entity.User;
import com.mumeom.backend.domain.account.mapper.UserMapper;
import com.mumeom.backend.domain.account.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;

    public UserServiceImpl(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public User getActiveUser(String userId) {
        return userMapper.findByIdActive(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "사용자를 찾을 수 없습니다."));
    }

    @Override
    @Transactional
    public void updateProfile(String userId, UpdateProfileRequest request) {
        getActiveUser(userId);
        userMapper.updateProfile(userId, request.nickname(), request.bio(), request.homeRegionCd());
    }

    @Override
    @Transactional
    public void withdraw(String userId) {
        // 실제 파기는 account_deletion_jobs 워커가 단계별로 수행한다 (batch 도메인 4.5절 참고).
        // 여기서는 조회 차단을 위한 소프트 삭제 플래그만 세운다.
        userMapper.markDeleted(userId);
    }
}
