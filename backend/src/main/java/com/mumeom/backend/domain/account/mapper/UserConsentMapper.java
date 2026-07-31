package com.mumeom.backend.domain.account.mapper;

import com.mumeom.backend.domain.account.entity.UserConsent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserConsentMapper {

    void insert(UserConsent consent);

    List<UserConsent> findValidByUser(@Param("userId") String userId);

    boolean hasValidConsent(@Param("userId") String userId, @Param("consentType") String consentType);

    void withdraw(@Param("userId") String userId, @Param("consentType") String consentType);
}
