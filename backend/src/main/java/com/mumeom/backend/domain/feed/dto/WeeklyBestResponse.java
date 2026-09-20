package com.mumeom.backend.domain.feed.dto;

import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;

import java.util.List;

/**
 * 실명(이메일)·일 단위 날짜·user_id는 절대 포함하지 않는다. 닉네임은 표시용으로만 노출한다.
 * photoUrl은 공유자가 직접 만든 인생네컷 합성 이미지뿐이다(없으면 null).
 */
public record WeeklyBestResponse(
        String shareId,
        String nickname,
        String wellnessTypeSnapshot,
        String bestAxisLabel,
        Short bestDeltaValue,
        String reviewText,
        String visitedYm,
        String photoUrl,
        List<FeedTripStopResponse> stops
) {
    public static WeeklyBestResponse from(SharedRecordWithStops entry) {
        var entity = entry.record();
        String label = "몸";
        short best = orMin(entity.getDeltaBodyRelaxation());

        if (orMin(entity.getDeltaMentalCalm()) > best) {
            best = orMin(entity.getDeltaMentalCalm());
            label = "마음";
        }
        if (orMin(entity.getDeltaVitality()) > best) {
            best = orMin(entity.getDeltaVitality());
            label = "활력";
        }
        if (orMin(entity.getDeltaRecoverySense()) > best) {
            best = orMin(entity.getDeltaRecoverySense());
            label = "회복";
        }

        List<FeedTripStopResponse> stops = entry.stops().stream().map(FeedTripStopResponse::from).toList();
        // 네 축 델타가 전부 null이면 best가 초기 센티널(Short.MIN_VALUE) 그대로다 — 그대로 내보내면
        // 화면에 "+-32768"처럼 찍히므로 축 라벨·값 모두 null로 내려 프론트가 해당 영역을 숨기게 한다.
        boolean noDelta = best == Short.MIN_VALUE;
        return new WeeklyBestResponse(entity.getShareId(), entity.getNickname(), entity.getWellnessTypeSnapshot(),
                noDelta ? null : label, noDelta ? null : best,
                entity.getReviewText(), entity.getVisitedYm(), entry.photoUrl(), stops);
    }

    private static short orMin(Short value) {
        return value == null ? Short.MIN_VALUE : value;
    }
}
