package com.mumeom.backend.domain.record.service.impl;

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
                request.photoLocalKey(), request.memo(), Instant.now());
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
}
