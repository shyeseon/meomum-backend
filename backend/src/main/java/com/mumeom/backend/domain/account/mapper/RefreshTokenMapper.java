package com.mumeom.backend.domain.account.mapper;

import com.mumeom.backend.domain.account.entity.RefreshToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;

@Mapper
public interface RefreshTokenMapper {

    void insert(RefreshToken refreshToken);

    Optional<RefreshToken> findActiveByHash(@Param("tokenHash") String tokenHash);

    void revoke(@Param("tokenId") String tokenId, @Param("reason") String reason);

    void revokeAllForUser(@Param("userId") String userId, @Param("reason") String reason);
}
