package com.mumeom.backend.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mumeom.jwt")
public record JwtProperties(String secret, long accessExpireMinutes, long refreshExpireDays) {
}
