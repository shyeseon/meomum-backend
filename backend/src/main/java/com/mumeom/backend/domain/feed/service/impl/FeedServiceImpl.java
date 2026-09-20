package com.mumeom.backend.domain.feed.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.account.mapper.UserConsentMapper;
import com.mumeom.backend.domain.feed.entity.SharedRecord;
import com.mumeom.backend.domain.feed.entity.SharedRecordReport;
import com.mumeom.backend.domain.feed.entity.SharedRecordWithStops;
import com.mumeom.backend.domain.feed.mapper.SharedRecordMapper;
import com.mumeom.backend.domain.feed.mapper.SharedRecordReportMapper;
import com.mumeom.backend.domain.feed.service.FeedService;
import com.mumeom.backend.common.storage.PhotoStorageService;
import com.mumeom.backend.domain.record.entity.TripRecord;
import com.mumeom.backend.domain.record.mapper.SetlogMapper;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.mapper.TripItineraryItemMapper;
import com.mumeom.backend.domain.trip.mapper.TripMapper;
import com.mumeom.backend.domain.wellness.entity.WellnessTypeResult;
import com.mumeom.backend.domain.wellness.mapper.WellnessTypeResultMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
public class FeedServiceImpl implements FeedService {

    private static final DateTimeFormatter VISITED_YM_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final SharedRecordMapper sharedRecordMapper;
    private final SharedRecordReportMapper sharedRecordReportMapper;
    private final UserConsentMapper userConsentMapper;
    private final TripMapper tripMapper;
    private final TripRecordMapper tripRecordMapper;
    private final WellnessTypeResultMapper wellnessTypeResultMapper;
    private final TripItineraryItemMapper tripItineraryItemMapper;
    private final SetlogMapper setlogMapper;
    private final PhotoStorageService photoStorageService;

    public FeedServiceImpl(SharedRecordMapper sharedRecordMapper, SharedRecordReportMapper sharedRecordReportMapper,
                            UserConsentMapper userConsentMapper, TripMapper tripMapper,
                            TripRecordMapper tripRecordMapper, WellnessTypeResultMapper wellnessTypeResultMapper,
                            TripItineraryItemMapper tripItineraryItemMapper, SetlogMapper setlogMapper,
                            PhotoStorageService photoStorageService) {
        this.sharedRecordMapper = sharedRecordMapper;
        this.sharedRecordReportMapper = sharedRecordReportMapper;
        this.userConsentMapper = userConsentMapper;
        this.tripMapper = tripMapper;
        this.tripRecordMapper = tripRecordMapper;
        this.wellnessTypeResultMapper = wellnessTypeResultMapper;
        this.tripItineraryItemMapper = tripItineraryItemMapper;
        this.setlogMapper = setlogMapper;
        this.photoStorageService = photoStorageService;
    }

    @Override
    public List<SharedRecordWithStops> getPublicFeed(String wellnessType, int page, int size) {
        return sharedRecordMapper.findPublicFeed(wellnessType, size, page * size)
                .stream().map(this::withStops).toList();
    }

    @Override
    public Optional<SharedRecordWithStops> getWeeklyBest() {
        return sharedRecordMapper.findWeeklyBest().map(this::withStops);
    }

    /**
     * 방문지 목록(스냅샷 필드만)과, 공유자가 그 여행에서 만든 인생네컷 합성 이미지 URL을 트립 단위로 붙인다.
     * 사진은 본인이 직접 합성해 올린 결과물 한 장뿐이다 — 원본 낱장은 서버에 없다.
     */
    private SharedRecordWithStops withStops(SharedRecord record) {
        String photoUrl = setlogMapper.findLatestPhotoKeyByTrip(record.getTripId(), record.getUserId())
                .map(photoStorageService::publicUrl)
                .orElse(null);
        return new SharedRecordWithStops(record, tripItineraryItemMapper.findByTrip(record.getTripId()), photoUrl);
    }

    @Override
    public Optional<SharedRecord> getMyShareForTrip(String userId, String tripId) {
        return sharedRecordMapper.findMyShareForTrip(userId, tripId);
    }

    @Override
    @Transactional
    public String shareTrip(String userId, String tripId, String reviewText) {
        if (!userConsentMapper.hasValidConsent(userId, "SHARE")) {
            throw new BusinessException(ErrorCode.REQUIRED_CONSENT_MISSING, "공개 공유 동의가 필요합니다.");
        }
        if (sharedRecordMapper.findMyShareForTrip(userId, tripId).isPresent()) {
            throw new BusinessException(ErrorCode.CONFLICT, "이미 공유한 여행이에요.");
        }
        Trip trip = tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "여행을 찾을 수 없습니다."));

        List<TripRecord> tripRecords = tripRecordMapper.findByTrip(tripId);
        TripRecord before = tripRecords.stream().filter(r -> "BEFORE".equals(r.getRecordPhase())).findFirst().orElse(null);
        TripRecord after = tripRecords.stream().filter(r -> "AFTER".equals(r.getRecordPhase())).findFirst().orElse(null);

        // shared_records.wellness_type_snapshot이 NOT NULL이라 유형 없이 공유하면 DB에서 터진다(500).
        // 미리 검사해서 사용자가 조치할 수 있는 400으로 돌려준다.
        String wellnessType = wellnessTypeResultMapper.findCurrent(userId)
                .map(WellnessTypeResult::getWellnessType)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT,
                        "웰니스 유형 검사를 먼저 완료한 뒤 공유할 수 있어요."));
        String visitedYm = trip.getStartDate() == null ? null : trip.getStartDate().format(VISITED_YM_FORMAT);

        String shareId = Ulid.generate();
        // TODO: 진짜 PII 검수(리뷰 텍스트에 실명·연락처 등이 섞여 있는지)가 아직 없다. 검수가 붙기 전까지는
        // 공유 즉시 PASSED로 둔다 — review_text가 4축 점수 옆 짧은 후기뿐이라 우선순위상 리스크는 낮다고 판단.
        // 검수 로직이 생기면 여기를 다시 PENDING으로 바꾸고, 검수 통과 시 PASSED로 갱신하는 절차를 넣는다.
        SharedRecord record = new SharedRecord(shareId, userId, tripId, null, wellnessType,
                delta(before, after, TripRecord::getScoreBodyRelaxation),
                delta(before, after, TripRecord::getScoreMentalCalm),
                delta(before, after, TripRecord::getScoreVitality),
                delta(before, after, TripRecord::getScoreRecoverySense),
                reviewText, visitedYm, "PUBLIC", "PASSED", Instant.now());
        sharedRecordMapper.insert(record);
        return shareId;
    }

    private static Short delta(TripRecord before, TripRecord after, java.util.function.Function<TripRecord, Short> axis) {
        if (before == null || after == null) {
            return null;
        }
        Short beforeValue = axis.apply(before);
        Short afterValue = axis.apply(after);
        if (beforeValue == null || afterValue == null) {
            return null;
        }
        return (short) (afterValue - beforeValue);
    }

    @Override
    @Transactional
    public void unshare(String userId, String shareId) {
        int updated = sharedRecordMapper.updateStatusForOwner(shareId, userId, "HIDDEN_BY_USER");
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "공유한 기록을 찾을 수 없습니다.");
        }
    }

    @Override
    @Transactional
    public void report(String userId, String shareId, String reasonCode, String reasonText) {
        sharedRecordReportMapper.insert(new SharedRecordReport(
                Ulid.generate(), shareId, userId, reasonCode, reasonText, "PENDING", Instant.now()));
    }
}
