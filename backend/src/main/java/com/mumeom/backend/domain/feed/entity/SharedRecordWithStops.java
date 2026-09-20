package com.mumeom.backend.domain.feed.entity;

import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

import java.util.List;

/**
 * 피드 표시용 SharedRecord + 그 여행의 방문지 목록. stops는 어디까지나 title_snapshot/facility_name_snapshot
 * 같은 스냅샷 필드만 쓴다 — memo, 정확한 좌표(mapX/mapY), user_id 같은 건 여기서 절대 밖으로 안 나간다
 * (FeedTripStopResponse가 그 필드들만 골라 옮긴다).
 * photoUrl은 공유자가 그 여행에서 직접 만든 인생네컷 합성 이미지의 S3 공개 URL이다 — 원본 낱장 사진은
 * 서버에 없으므로(사진 비저장 원칙) 여기에 실릴 수 없다. 없으면 null.
 */
public record SharedRecordWithStops(SharedRecord record, List<TripItineraryItem> stops, String photoUrl) {
}
