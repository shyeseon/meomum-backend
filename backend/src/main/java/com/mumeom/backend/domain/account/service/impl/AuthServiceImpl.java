package com.mumeom.backend.domain.account.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.common.security.JwtTokenProvider;
import com.mumeom.backend.domain.account.dto.SignupRequest;
import com.mumeom.backend.domain.account.dto.TokenPairResponse;
import com.mumeom.backend.domain.account.entity.RefreshToken;
import com.mumeom.backend.domain.account.entity.User;
import com.mumeom.backend.domain.account.entity.UserConsent;
import com.mumeom.backend.domain.account.mapper.RefreshTokenMapper;
import com.mumeom.backend.domain.account.mapper.UserConsentMapper;
import com.mumeom.backend.domain.account.mapper.UserMapper;
import com.mumeom.backend.domain.account.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    /** SENSITIVE_HEALTH·AI_PROCESSING은 필수 동의. 서비스 진입 자체를 막는 절대 규칙. */
    private static final Set<String> REQUIRED_CONSENTS = Set.of("TERMS", "PRIVACY", "SENSITIVE_HEALTH", "AI_PROCESSING");

    private final UserMapper userMapper;
    private final UserConsentMapper userConsentMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final long refreshExpireDays;

    public AuthServiceImpl(UserMapper userMapper,
                            UserConsentMapper userConsentMapper,
                            RefreshTokenMapper refreshTokenMapper,
                            PasswordEncoder passwordEncoder,
                            JwtTokenProvider jwtTokenProvider,
                            @org.springframework.beans.factory.annotation.Value("${mumeom.jwt.refresh-expire-days:14}") long refreshExpireDays) {
        this.userMapper = userMapper;
        this.userConsentMapper = userConsentMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshExpireDays = refreshExpireDays;
    }

    @Override
    @Transactional
    public String signup(SignupRequest request) {
        if (userMapper.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        Set<String> agreedRequired = request.consents().stream()
                .filter(SignupRequest.ConsentInput::agreed)
                .map(SignupRequest.ConsentInput::consentType)
                .collect(java.util.stream.Collectors.toSet());
        if (!agreedRequired.containsAll(REQUIRED_CONSENTS)) {
            throw new BusinessException(ErrorCode.REQUIRED_CONSENT_MISSING);
        }

        String userId = Ulid.generate();
        String passwordHash = passwordEncoder.encode(request.password());
        userMapper.insert(User.newSignup(userId, request.email(), request.nickname(), passwordHash));

        for (SignupRequest.ConsentInput consent : request.consents()) {
            userConsentMapper.insert(new UserConsent(
                    Ulid.generate(), userId, consent.consentType(), consent.policyVersion(), null,
                    REQUIRED_CONSENTS.contains(consent.consentType()), consent.agreed(), "SIGNUP",
                    Instant.now(), null));
        }
        return userId;
    }

    @Override
    @Transactional
    public TokenPairResponse login(String email, String rawPassword, String deviceLabel, String userAgent, String ipAddress) {
        User user = userMapper.findByEmailActive(email)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        userMapper.updateLastLoginAt(user.getUserId());
        return issueTokenPair(user.getUserId(), deviceLabel, userAgent, ipAddress);
    }

    @Override
    @Transactional
    public TokenPairResponse refresh(String rawRefreshToken) {
        String tokenHash = sha256(rawRefreshToken);
        RefreshToken existing = refreshTokenMapper.findActiveByHash(tokenHash)
                .orElseThrow(() -> new BusinessException(ErrorCode.REFRESH_TOKEN_INVALID));
        // Rotation: 기존 토큰은 즉시 폐기하고 새 토큰을 발급한다.
        refreshTokenMapper.revoke(existing.getTokenId(), "ROTATED");
        return issueTokenPair(existing.getUserId(), existing.getDeviceLabel(), existing.getUserAgent(), existing.getIpAddress());
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        String tokenHash = sha256(rawRefreshToken);
        refreshTokenMapper.findActiveByHash(tokenHash)
                .ifPresent(token -> refreshTokenMapper.revoke(token.getTokenId(), "LOGOUT"));
    }

    private TokenPairResponse issueTokenPair(String userId, String deviceLabel, String userAgent, String ipAddress) {
        String accessToken = jwtTokenProvider.createAccessToken(userId);
        String rawRefreshToken = Ulid.generate() + Ulid.generate();
        Instant expiresAt = Instant.now().plus(refreshExpireDays, ChronoUnit.DAYS);
        refreshTokenMapper.insert(RefreshToken.issue(
                Ulid.generate(), userId, sha256(rawRefreshToken), deviceLabel, userAgent, ipAddress, expiresAt));
        return TokenPairResponse.of(accessToken, rawRefreshToken);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
