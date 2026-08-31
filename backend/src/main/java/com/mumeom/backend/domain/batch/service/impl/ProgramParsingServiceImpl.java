package com.mumeom.backend.domain.batch.service.impl;

import com.mumeom.backend.domain.batch.service.ProgramParsingService;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BACKEND.md 4.2절 파싱 규칙 구현.
 * 1) HTML 제거는 정규식이 아니라 파서(Jsoup)
 * 2) 구분자 우선순위: "/" -> 줄바꿈·"·" -> ","
 * 3) 괄호 안에 콤마가 있으면 괄호 안이 실제 목록
 * 4) 노이즈 제거: 운영, 가능, 문의, 예약, 상시, 프로그램
 * 5) 길이 2~50자만 채택
 */
@Service
public class ProgramParsingServiceImpl implements ProgramParsingService {

    private static final Set<String> NOISE_WORDS = Set.of("운영", "가능", "문의", "예약", "상시", "프로그램");
    private static final Pattern TIME_PATTERN = Pattern.compile("\\d{1,2}:\\d{2}");
    private static final Pattern PRICE_PATTERN = Pattern.compile("[\\d,]+\\s*원");
    private static final Pattern WEEKDAY_PATTERN = Pattern.compile("[월화수목금토일]요?일?");
    private static final Pattern PARENS_WITH_COMMA = Pattern.compile("\\(([^()]*,[^()]*)\\)");
    private static final Pattern RESERVATION_PATTERN =
            Pattern.compile("예약\\s*필수|사전\\s*예약|예약제|100\\s*%\\s*(사전\\s*)?예약");

    @Override
    public List<ParsedCandidate> parse(String expGuideRaw) {
        if (expGuideRaw == null || expGuideRaw.isBlank()) {
            return List.of();
        }
        String plainText = Jsoup.parse(expGuideRaw).text();

        List<String> tokens = new ArrayList<>();
        var parensMatcher = PARENS_WITH_COMMA.matcher(plainText);
        if (parensMatcher.find()) {
            // 괄호 안에 콤마가 있으면 괄호 안이 실제 목록이다.
            tokens.addAll(splitByDelimiterPriority(parensMatcher.group(1)));
        } else {
            tokens.addAll(splitByDelimiterPriority(plainText));
        }

        List<ParsedCandidate> candidates = new ArrayList<>();
        for (String rawToken : tokens) {
            String candidate = rawToken.strip();
            if (candidate.length() < 2 || candidate.length() > 50) {
                continue;
            }
            if (NOISE_WORDS.contains(candidate)) {
                continue;
            }
            String normalized = normalize(candidate);
            candidates.add(new ParsedCandidate(candidate, normalized, scoreConfidence(candidate)));
        }
        return candidates;
    }

    private List<String> splitByDelimiterPriority(String text) {
        if (text.contains("/")) {
            return List.of(text.split("/"));
        }
        if (text.contains("\n") || text.contains("·")) {
            return List.of(text.split("[\\n·]"));
        }
        return List.of(text.split(","));
    }

    private BigDecimal scoreConfidence(String candidate) {
        if (TIME_PATTERN.matcher(candidate).find()) {
            return BigDecimal.valueOf(0.3);
        }
        if (PRICE_PATTERN.matcher(candidate).find()) {
            return BigDecimal.valueOf(0.3);
        }
        if (WEEKDAY_PATTERN.matcher(candidate).find()) {
            return BigDecimal.valueOf(0.4);
        }
        if (candidate.length() > 30) {
            return BigDecimal.valueOf(0.5);
        }
        return BigDecimal.valueOf(0.9);
    }

    private String normalize(String name) {
        return name.replaceAll("\\s+", "").toLowerCase();
    }

    @Override
    public String buildSourceKey(String facilityId, String normalizedName) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = facilityId + "|" + normalizedName;
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public boolean needsReservation(String restDate, String overview) {
        return containsReservationKeyword(restDate) || containsReservationKeyword(overview);
    }

    private boolean containsReservationKeyword(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String plainText = Jsoup.parse(text).text();
        return RESERVATION_PATTERN.matcher(plainText).find();
    }
}
