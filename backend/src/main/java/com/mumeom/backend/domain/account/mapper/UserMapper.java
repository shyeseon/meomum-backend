package com.mumeom.backend.domain.account.mapper;

import com.mumeom.backend.domain.account.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface UserMapper {

    void insert(User user);

    Optional<User> findByIdActive(@Param("userId") String userId);

    Optional<User> findByEmailActive(@Param("email") String email);

    Optional<User> findByOAuth(@Param("provider") String provider, @Param("oauthId") String oauthId);

    boolean existsByEmail(@Param("email") String email);

    void updateProfile(@Param("userId") String userId,
                        @Param("nickname") String nickname,
                        @Param("bio") String bio,
                        @Param("homeRegionCd") String homeRegionCd);

    void updateLastLoginAt(@Param("userId") String userId);

    void markDeleted(@Param("userId") String userId);
}
