package com.mumeom.backend.domain.batch.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.entity.ApiSyncLog;
import com.mumeom.backend.domain.batch.mapper.ApiSyncLogMapper;
import com.mumeom.backend.domain.batch.service.ProgramParsingService;
import com.mumeom.backend.domain.batch.service.TourApiSyncService;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/**
 * 한국관광공사 TourAPI(국문 관광정보 서비스 4.0) 웰니스 관련 시설 동기화.
 * areaBasedList2(지역기반목록)로 설정된 지역·contentTypeId를 훑어 facilities를 채우고,
 * 이어서 detailCommon2/detailIntro2로 상세 정보를 보강한다. 웰니스 유형(wellness_type) 자체는
 * 여기서 정하지 않는다 — 그건 큐레이션 컬럼이라 별도 배치(WellnessClassificationService)가
 * LLM으로 분류해 명시적으로 확정한다.
 */
@Slf4j
@Service
public class TourApiSyncServiceImpl implements TourApiSyncService {

    private static final DateTimeFormatter MODIFIED_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final FacilityMapper facilityMapper;
    private final ProgramMapper programMapper;
    private final ProgramParsingService programParsingService;
    private final ApiSyncLogMapper apiSyncLogMapper;
    private final TourApiClient tourApiClient;
    private final List<String> wellnessRegions;
    private final List<String> wellnessContentTypes;

    public TourApiSyncServiceImpl(FacilityMapper facilityMapper, ProgramMapper programMapper,
                                   ProgramParsingService programParsingService, ApiSyncLogMapper apiSyncLogMapper,
                                   TourApiClient tourApiClient,
                                   @Value("${mumeom.tour-api.wellness-regions:51,44}") String wellnessRegions,
                                   @Value("${mumeom.tour-api.wellness-content-types:12}") String wellnessContentTypes) {
        this.facilityMapper = facilityMapper;
        this.programMapper = programMapper;
        this.programParsingService = programParsingService;
        this.apiSyncLogMapper = apiSyncLogMapper;
        this.tourApiClient = tourApiClient;
        this.wellnessRegions = splitCsv(wellnessRegions);
        this.wellnessContentTypes = splitCsv(wellnessContentTypes);
    }

    private static List<String> splitCsv(String value) {
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    @Override
    @Transactional
    public SyncResultResponse syncFacilityList() {
        Instant startedAt = Instant.now();
        if (!tourApiClient.isConfigured()) {
            log.warn("TOUR_API_KEY가 설정되지 않아 LIST 동기화를 건너뜁니다.");
            apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "LIST", 0, 0, 0, 0, 0,
                    "SKIPPED", "TOUR_API_KEY not configured", startedAt, Instant.now()));
            return new SyncResultResponse("LIST", 0, 0, 0, 0);
        }

        int total = 0;
        int inserted = 0;
        int updated = 0;
        int failed = 0;

        for (String ldongRegnCd : wellnessRegions) {
            for (String contentTypeId : wellnessContentTypes) {
                List<JsonNode> items;
                try {
                    items = tourApiClient.fetchAreaBasedList(ldongRegnCd, contentTypeId);
                } catch (Exception e) {
                    log.warn("areaBasedList2 수집 실패: region={}, contentTypeId={}", ldongRegnCd, contentTypeId, e);
                    failed++;
                    continue;
                }

                for (JsonNode item : items) {
                    total++;
                    try {
                        String contentId = item.path("contentid").asText(null);
                        if (contentId == null || contentId.isBlank()) continue;

                        boolean exists = facilityMapper.findByContentId(contentId).isPresent();
                        Facility facility = fromListItem(item, ldongRegnCd, contentTypeId, startedAt);
                        facilityMapper.upsertFromApi(facility);
                        if (exists) updated++; else inserted++;
                    } catch (Exception e) {
                        failed++;
                        log.warn("시설 LIST upsert 실패: contentId={}", item.path("contentid").asText(""), e);
                    }
                }
            }
        }

        String status = failed == 0 ? "SUCCESS" : (total > failed ? "PARTIAL" : "FAILED");
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "LIST", total, inserted, updated, 0, failed,
                status, null, startedAt, Instant.now()));
        return new SyncResultResponse("LIST", total, inserted, updated, 0);
    }

    private Facility fromListItem(JsonNode item, String fallbackLdongRegnCd, String contentTypeId, Instant seenAt) {
        String contentId = item.path("contentid").asText(null);
        String ldongRegnCd = orDefault(item.path("lDongRegnCd").asText(null), fallbackLdongRegnCd);
        return new Facility(
                Ulid.generate(), // 신규일 때만 쓰인다 — ON CONFLICT(content_id)는 기존 facility_id를 유지한다.
                contentId,
                contentTypeId,
                item.path("title").asText(""),
                item.path("cat3").asText(null),
                item.path("addr1").asText(null),
                item.path("addr2").asText(null),
                null, // zipCd는 detailCommon2에서 채운다
                ldongRegnCd,
                item.path("lDongSignguCd").asText(null),
                parseDecimal(item.path("mapx").asText(null)),
                parseDecimal(item.path("mapy").asText(null)),
                item.path("firstimage").asText(null),
                item.path("firstimage2").asText(null),
                null, // tel은 detailCommon2에서 채운다
                null, // overview는 detailCommon2에서 채운다
                null, null, null, // useTime/restDate/parking은 detailIntro2에서 채운다
                null, // expGuideRaw
                parseModifiedTime(item.path("modifiedtime").asText(null)),
                true,
                seenAt,
                null, false, false, null, false, null, // 큐레이션 컬럼 — upsertFromApi가 애초에 SET 안 함
                true,
                seenAt,
                seenAt);
    }

    @Override
    @Transactional
    public SyncResultResponse syncFacilityDetail() {
        Instant startedAt = Instant.now();
        if (!tourApiClient.isConfigured()) {
            log.warn("TOUR_API_KEY가 설정되지 않아 DETAIL 동기화를 건너뜁니다.");
            apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "DETAIL_INTRO", 0, 0, 0, 0, 0,
                    "SKIPPED", "TOUR_API_KEY not configured", startedAt, Instant.now()));
            return new SyncResultResponse("DETAIL_INTRO", 0, 0, 0, 0);
        }

        List<Facility> targets = facilityMapper.findAllActiveNeedingDetail();
        int total = 0;
        int updated = 0;
        int failed = 0;

        for (Facility facility : targets) {
            total++;
            try {
                JsonNode common = tourApiClient.fetchDetailCommon(facility.getContentId(), facility.getContentTypeId());
                JsonNode intro = tourApiClient.fetchDetailIntro(facility.getContentId(), facility.getContentTypeId());
                if (common == null && intro == null) {
                    failed++;
                    continue;
                }

                Facility merged = mergeDetail(facility, common, intro, startedAt);
                facilityMapper.upsertFromApi(merged);
                updated++;
            } catch (Exception e) {
                failed++;
                log.warn("시설 DETAIL 갱신 실패: facilityId={}, contentId={}", facility.getFacilityId(), facility.getContentId(), e);
            }
        }

        String status = failed == 0 ? "SUCCESS" : (total > failed ? "PARTIAL" : "FAILED");
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "DETAIL_INTRO", total, 0, updated, 0, failed,
                status, null, startedAt, Instant.now()));
        return new SyncResultResponse("DETAIL_INTRO", total, 0, updated, 0);
    }

    private Facility mergeDetail(Facility base, JsonNode common, JsonNode intro, Instant seenAt) {
        String overview = common != null ? common.path("overview").asText(null) : null;
        String zipCd = common != null ? common.path("zipcode").asText(null) : null;
        String tel = common != null ? common.path("tel").asText(null) : null;
        BigDecimal mapX = common != null ? parseDecimal(common.path("mapx").asText(null)) : null;
        BigDecimal mapY = common != null ? parseDecimal(common.path("mapy").asText(null)) : null;
        String firstImage = common != null ? common.path("firstimage").asText(null) : null;

        // detailIntro2는 contentTypeId별로 필드명이 다르다(예: 관광지=usetime/restdate/parking,
        // 숙박=checkintime 등). 여기선 관광지(12) 기준 필드만 우선 매핑하고, 없으면 null로 둔다.
        String useTime = intro != null ? firstNonBlank(intro.path("usetime").asText(null),
                intro.path("usetimeculture").asText(null)) : null;
        String restDate = intro != null ? firstNonBlank(intro.path("restdate").asText(null),
                intro.path("restdateculture").asText(null)) : null;
        String parking = intro != null ? firstNonBlank(intro.path("parking").asText(null),
                intro.path("parkingculture").asText(null)) : null;
        // 체험 안내 원문 후보 — 프로그램 파싱(ProgramParsingService)의 입력. detailIntro2에 없으면 overview로 대체.
        String expGuideRaw = firstNonBlank(intro != null ? intro.path("expguide").asText(null) : null, overview);

        return new Facility(
                base.getFacilityId(), base.getContentId(), base.getContentTypeId(), base.getFacilityName(),
                base.getThemaCd(), base.getBaseAddr(), base.getDetailAddr(),
                orDefault(zipCd, base.getZipCd()), base.getLdongRegnCd(), base.getLdongSignguCd(),
                orDefault(mapX, base.getMapX()), orDefault(mapY, base.getMapY()),
                orDefault(firstImage, base.getFirstImage()), base.getFirstImage2(),
                orDefault(tel, base.getTel()), orDefault(overview, base.getOverview()),
                orDefault(useTime, base.getUseTime()), orDefault(restDate, base.getRestDate()),
                orDefault(parking, base.getParking()), orDefault(expGuideRaw, base.getExpGuideRaw()),
                base.getApiMdfcnAt(), true, seenAt,
                null, false, false, null, false, null,
                true, base.getCreatedAt(), seenAt);
    }

    private static String firstNonBlank(String a, String b) {
        return (a != null && !a.isBlank()) ? a : b;
    }

    private static <T> T orDefault(T value, T fallback) {
        return value != null ? value : fallback;
    }

    private static BigDecimal parseDecimal(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Instant parseModifiedTime(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDateTime.parse(value, MODIFIED_TIME_FORMAT).atZone(ZoneId.of("Asia/Seoul")).toInstant();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * facilities.exp_guide_raw를 순회해 프로그램 후보를 파싱하고 source_key 기준 UPSERT한다.
     * parse_confidence와 무관하게 자동 파싱 결과는 항상 source_kind='PARSED'로 저장되며
     * (Program.isSelectableForItinerary()가 PARSED를 제외하므로) VERIFIED로 검수 승격되기 전까지
     * 코스 담기에 노출되지 않는다 — 낮은 신뢰도 후보를 별도 큐에 옮길 필요가 없다.
     */
    @Override
    @Transactional
    public SyncResultResponse parsePrograms() {
        Instant startedAt = Instant.now();
        List<Facility> facilities = facilityMapper.findAllActiveWithExpGuide();

        int totalCandidates = 0;
        int insertedCnt = 0;
        int updatedCnt = 0;
        int deactivatedCnt = 0;
        int failedCnt = 0;

        for (Facility facility : facilities) {
            try {
                List<ProgramParsingService.ParsedCandidate> candidates =
                        programParsingService.parse(facility.getExpGuideRaw());
                boolean needsReservation =
                        programParsingService.needsReservation(facility.getRestDate(), facility.getOverview());

                for (ProgramParsingService.ParsedCandidate candidate : candidates) {
                    totalCandidates++;
                    String sourceKey = programParsingService.buildSourceKey(
                            facility.getFacilityId(), candidate.normalizedName());
                    boolean exists = programMapper.findBySourceKey(sourceKey).isPresent();

                    Program program = new Program(
                            Ulid.generate(),
                            facility.getFacilityId(),
                            sourceKey,
                            candidate.programName(),
                            candidate.normalizedName(),
                            facility.getWellnessType(),
                            null,
                            null,
                            null,
                            needsReservation,
                            null,
                            null,
                            null,
                            null,
                            "PARSED",
                            candidate.confidence(),
                            true,
                            Instant.now());
                    programMapper.upsertBySourceKey(program);

                    if (exists) {
                        updatedCnt++;
                    } else {
                        insertedCnt++;
                    }
                }

                // 이번 배치에서 발견되지 않은 PARSED 항목만 비활성화. VERIFIED·MANUAL은 수작업 결과이므로 건드리지 않는다.
                deactivatedCnt += programMapper.deactivateNotSeenSince(facility.getFacilityId(), startedAt);
            } catch (Exception e) {
                failedCnt++;
                log.warn("program parsing failed: facilityId={}", facility.getFacilityId(), e);
            }
        }

        String status = failedCnt == 0 ? "SUCCESS" : (facilities.size() > failedCnt ? "PARTIAL" : "FAILED");
        apiSyncLogMapper.insert(new ApiSyncLog(Ulid.generate(), "PARSE_PROGRAM", totalCandidates, insertedCnt,
                updatedCnt, deactivatedCnt, failedCnt, status, null, startedAt, Instant.now()));
        return new SyncResultResponse("PARSE_PROGRAM", totalCandidates, insertedCnt, updatedCnt, deactivatedCnt);
    }
}
