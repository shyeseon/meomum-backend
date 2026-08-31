package com.mumeom.backend.domain.record.service.impl;

import com.mumeom.backend.common.exception.BusinessException;
import com.mumeom.backend.common.exception.ErrorCode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.record.dto.SetlogRequest;
import com.mumeom.backend.domain.record.entity.Setlog;
import com.mumeom.backend.domain.record.mapper.SetlogMapper;
import com.mumeom.backend.domain.record.service.SetlogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class SetlogServiceImpl implements SetlogService {

    private final SetlogMapper setlogMapper;

    public SetlogServiceImpl(SetlogMapper setlogMapper) {
        this.setlogMapper = setlogMapper;
    }

    @Override
    @Transactional
    public Setlog create(String userId, SetlogRequest request) {
        String setlogId = Ulid.generate();
        Setlog setlog = new Setlog(setlogId, userId, request.tripId(), request.itineraryItemId(), LocalDate.now(),
                request.title(), request.locationName(), request.mainEmotion(), request.scoreBodyRelaxation(),
                request.scoreMentalCalm(), request.scoreVitality(), request.scoreRecoverySense(),
                request.photoLocalKey(), request.photoObjectKey(), request.memo(), Instant.now());
        setlogMapper.insert(setlog);
        if (request.emotionTagCodes() != null) {
            request.emotionTagCodes().forEach(tag -> setlogMapper.insertEmotionTag(setlogId, tag));
        }
        return setlog;
    }

    @Override
    public List<Setlog> getMine(String userId, int limit) {
        return setlogMapper.findByUser(userId, limit);
    }

    @Override
    public Setlog getOne(String userId, String setlogId) {
        return setlogMapper.findByIdForUser(setlogId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SETLOG_NOT_FOUND));
    }

    @Override
    @Transactional
    public Setlog update(String userId, String setlogId, SetlogRequest request) {
        Setlog existing = getOne(userId, setlogId);
        Setlog updated = new Setlog(setlogId, userId, existing.getTripId(), existing.getItineraryItemId(),
                existing.getLogDate(), request.title(), request.locationName(), request.mainEmotion(),
                request.scoreBodyRelaxation(), request.scoreMentalCalm(), request.scoreVitality(),
                request.scoreRecoverySense(), request.photoLocalKey(), request.photoObjectKey(), request.memo(),
                existing.getCreatedAt());
        setlogMapper.update(updated);

        if (request.emotionTagCodes() != null) {
            setlogMapper.deleteEmotionTags(setlogId);
            request.emotionTagCodes().forEach(tag -> setlogMapper.insertEmotionTag(setlogId, tag));
        }
        return updated;
    }
}
