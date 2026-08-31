package com.mumeom.backend.domain.feed.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.account.mapper.UserConsentMapper;
import com.mumeom.backend.domain.feed.entity.SharedRecord;
import com.mumeom.backend.domain.feed.entity.SharedRecordReport;
import com.mumeom.backend.domain.feed.mapper.SharedRecordMapper;
import com.mumeom.backend.domain.feed.mapper.SharedRecordReportMapper;
import com.mumeom.backend.domain.feed.service.FeedService;
import com.mumeom.backend.domain.record.entity.TripRecord;
import com.mumeom.backend.domain.record.mapper.TripRecordMapper;
import com.mumeom.backend.domain.trip.entity.Trip;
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

    public FeedServiceImpl(SharedRecordMapper sharedRecordMapper, SharedRecordReportMapper sharedRecordReportMapper,
                            UserConsentMapper userConsentMapper, TripMapper tripMapper,
                            TripRecordMapper tripRecordMapper, WellnessTypeResultMapper wellnessTypeResultMapper) {
        this.sharedRecordMapper = sharedRecordMapper;
        this.sharedRecordReportMapper = sharedRecordReportMapper;
        this.userConsentMapper = userConsentMapper;
        this.tripMapper = tripMapper;
        this.tripRecordMapper = tripRecordMapper;
        this.wellnessTypeResultMapper = wellnessTypeResultMapper;
    }

    @Override
    public List<SharedRecord> getPublicFeed(String wellnessType, int page, int size) {
        return sharedRecordMapper.findPublicFeed(wellnessType, size, page * size);
    }

    @Override
    public Optional<SharedRecord> getWeeklyBest() {
        return sharedRecordMapper.findWeeklyBest();
    }

    @Override
    @Transactional
    public void shareTrip(String userId, String tripId, String reviewText) {
        if (!userConsentMapper.hasValidConsent(userId, "SHARE")) {
            throw new BusinessException(ErrorCode.REQUIRED_CONSENT_MISSING, "공개 공유 동의가 필요합니다.");
        }
        Trip trip = tripMapper.findByIdForUser(tripId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "여행을 찾을 수 없습니다."));

        List<TripRecord> tripRecords = tripRecordMapper.findByTrip(tripId);
        TripRecord before = tripRecords.stream().filter(r -> "BEFORE".equals(r.getRecordPhase())).findFirst().orElse(null);
        TripRecord after = tripRecords.stream().filter(r -> "AFTER".equals(r.getRecordPhase())).findFirst().orElse(null);

        String wellnessType = wellnessTypeResultMapper.findCurrent(userId)
                .map(WellnessTypeResult::getWellnessType).orElse(null);
        String visitedYm = trip.getStartDate() == null ? null : trip.getStartDate().format(VISITED_YM_FORMAT);

        SharedRecord record = new SharedRecord(Ulid.generate(), userId, tripId, null, wellnessType,
                delta(before, after, TripRecord::getScoreBodyRelaxation),
                delta(before, after, TripRecord::getScoreMentalCalm),
                delta(before, after, TripRecord::getScoreVitality),
                delta(before, after, TripRecord::getScoreRecoverySense),
                reviewText, visitedYm, "PUBLIC", "PENDING", Instant.now());
        sharedRecordMapper.insert(record);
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
        sharedRecordMapper.updateStatus(shareId, "HIDDEN_BY_USER");
    }

    @Override
    @Transactional
    public void report(String userId, String shareId, String reasonCode, String reasonText) {
        sharedRecordReportMapper.insert(new SharedRecordReport(
                Ulid.generate(), shareId, userId, reasonCode, reasonText, "PENDING", Instant.now()));
    }
}
