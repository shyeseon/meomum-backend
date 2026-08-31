package com.mumeom.backend.domain.record.service;

import com.mumeom.backend.domain.record.dto.SetlogRequest;
import com.mumeom.backend.domain.record.entity.Setlog;

import java.util.List;

public interface SetlogService {

    Setlog create(String userId, SetlogRequest request);

    List<Setlog> getMine(String userId, int limit);

    Setlog getOne(String userId, String setlogId);

    /** 사진을 다시 골라 재합성한 인생네컷으로 갈아 끼우는 경우도 포함해 통째로 덮어쓴다. */
    Setlog update(String userId, String setlogId, SetlogRequest request);
}
