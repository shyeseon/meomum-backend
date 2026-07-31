package com.mumeom.backend.domain.record.service;

import com.mumeom.backend.domain.record.dto.SetlogRequest;
import com.mumeom.backend.domain.record.entity.Setlog;

import java.util.List;

public interface SetlogService {

    Setlog create(String userId, SetlogRequest request);

    List<Setlog> getMine(String userId, int limit);
}
