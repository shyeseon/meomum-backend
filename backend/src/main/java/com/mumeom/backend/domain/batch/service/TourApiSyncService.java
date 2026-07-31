package com.mumeom.backend.domain.batch.service;

import com.mumeom.backend.domain.batch.dto.SyncResultResponse;

public interface TourApiSyncService {

    /** ① LIST: 목록 → facilities UPSERT(content_id 기준). 큐레이션 컬럼은 절대 갱신하지 않는다. */
    SyncResultResponse syncFacilityList();

    /** ② DETAIL_INTRO + ③ DETAIL_COMMON: 운영정보·expguide·overview → facilities 갱신. */
    SyncResultResponse syncFacilityDetail();

    /** ④ PARSE_PROGRAM: expguide 파싱 → programs UPSERT(source_key 기준). */
    SyncResultResponse parsePrograms();
}
