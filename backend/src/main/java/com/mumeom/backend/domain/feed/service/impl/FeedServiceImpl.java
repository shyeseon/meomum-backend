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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class FeedServiceImpl implements FeedService {

    private final SharedRecordMapper sharedRecordMapper;
    private final SharedRecordReportMapper sharedRecordReportMapper;
    private final UserConsentMapper userConsentMapper;

    public FeedServiceImpl(SharedRecordMapper sharedRecordMapper, SharedRecordReportMapper sharedRecordReportMapper,
                            UserConsentMapper userConsentMapper) {
        this.sharedRecordMapper = sharedRecordMapper;
        this.sharedRecordReportMapper = sharedRecordReportMapper;
        this.userConsentMapper = userConsentMapper;
    }

    @Override
    public List<SharedRecord> getPublicFeed(String wellnessType, int page, int size) {
        return sharedRecordMapper.findPublicFeed(wellnessType, size, page * size);
    }

    @Override
    @Transactional
    public void shareTrip(String userId, String tripId, String reviewText) {
        if (!userConsentMapper.hasValidConsent(userId, "SHARE")) {
            throw new BusinessException(ErrorCode.REQUIRED_CONSENT_MISSING, "공개 공유 동의가 필요합니다.");
        }
        // TODO: trip_reports/trip_records에서 4축 변화량·유형 스냅샷·방문월(YYYY-MM)을 계산해 채운다.
        SharedRecord record = new SharedRecord(Ulid.generate(), userId, tripId, null, "FOREST",
                null, null, null, null, reviewText, null, "PUBLIC", "PENDING", Instant.now());
        sharedRecordMapper.insert(record);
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
