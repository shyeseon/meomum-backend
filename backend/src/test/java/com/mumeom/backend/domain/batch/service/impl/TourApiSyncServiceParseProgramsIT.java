package com.mumeom.backend.domain.batch.service.impl;

import com.mumeom.backend.domain.batch.dto.SyncResultResponse;
import com.mumeom.backend.domain.batch.service.TourApiSyncService;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.catalog.entity.Program;
import com.mumeom.backend.domain.catalog.mapper.FacilityMapper;
import com.mumeom.backend.domain.catalog.mapper.ProgramMapper;
import com.mumeom.backend.support.DatabaseTest;
import com.mumeom.backend.support.Fixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 가데이터(facilities.exp_guide_raw) → parsePrograms() 배치 흐름 검증.
 * docs/TESTING.md 3.4절: source_key 안정성이 깨지면 배치 실행마다 program_id가 바뀌어
 * 사용자 일정 참조가 끊어지므로 재실행 시나리오를 반드시 포함한다.
 *
 * DatabaseTest의 클래스 단위 @Transactional을 여기서는 끈다(NOT_SUPPORTED). 한 테스트에서
 * parsePrograms()를 두 번 호출해 재실행 시나리오를 검증하는데, 두 호출이 같은 트랜잭션에 묶이면
 * PostgreSQL now()가 트랜잭션 시작 시각으로 고정돼(트랜잭션 내내 동일값) 재실행 감지에 쓰는
 * last_seen_at 비교가 실제 배치 흐름과 다르게 동작한다. 대신 @AfterEach로 가데이터를 직접 정리한다.
 */
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class TourApiSyncServiceParseProgramsIT extends DatabaseTest {

    @Autowired
    private TourApiSyncService tourApiSyncService;
    @Autowired
    private FacilityMapper facilityMapper;
    @Autowired
    private ProgramMapper programMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("DELETE FROM programs WHERE facility_id IN "
                + "(SELECT facility_id FROM facilities WHERE content_id LIKE 'CT-%')");
        jdbcTemplate.update("DELETE FROM facilities WHERE content_id LIKE 'CT-%'");
    }

    @Test
    void 시설_expGuideRaw를_파싱해_프로그램을_생성한다() {
        Facility facility = Fixtures.facilityWithExpGuide("CT-0001",
                "체험 프로그램(숲길명상, 차담 등) 운영",
                "매주 월요일 휴무 · 100% 사전예약제", "테스트 시설입니다.");
        facilityMapper.upsertFromApi(facility);

        SyncResultResponse result = tourApiSyncService.parsePrograms();

        assertThat(result.insertedCount()).isEqualTo(2);
        assertThat(result.totalCount()).isEqualTo(2);

        List<Program> programs = programsOf(facility.getFacilityId());
        assertThat(programs).extracting(Program::getProgramName)
                .containsExactlyInAnyOrder("숲길명상", "차담 등");
        assertThat(programs).allSatisfy(p -> {
            assertThat(p.getSourceKind()).isEqualTo("PARSED");
            assertThat(p.isNeedsReservation()).isTrue();
            assertThat(p.isSelectableForItinerary())
                    .as("PARSED는 검수 전까지 코스 담기에 노출되지 않는다")
                    .isFalse();
        });
    }

    @Test
    void 재실행해도_program_id가_유지된다() {
        Facility facility = Fixtures.facilityWithExpGuide("CT-0002", "숲길명상 / 차담");
        facilityMapper.upsertFromApi(facility);

        tourApiSyncService.parsePrograms();
        List<Program> firstRun = programsOf(facility.getFacilityId());

        SyncResultResponse secondResult = tourApiSyncService.parsePrograms();
        List<Program> secondRun = programsOf(facility.getFacilityId());

        assertThat(secondResult.updatedCount()).isEqualTo(2);
        assertThat(secondResult.insertedCount()).isZero();
        assertThat(secondRun).extracting(Program::getProgramId)
                .containsExactlyInAnyOrderElementsOf(
                        firstRun.stream().map(Program::getProgramId).toList());
    }

    @Test
    void 이번_배치에서_안_보이는_PARSED_프로그램은_비활성화된다() {
        Facility facility = Fixtures.facilityWithExpGuide("CT-0003", "숲길명상 / 차담");
        facilityMapper.upsertFromApi(facility);
        tourApiSyncService.parsePrograms();

        // exp_guide_raw가 "숲길명상"만 남도록 갱신 — "차담"은 이번 배치에서 더 이상 보이지 않는다.
        facilityMapper.upsertFromApi(Fixtures.facilityWithExpGuide("CT-0003", "숲길명상"));
        SyncResultResponse result = tourApiSyncService.parsePrograms();

        assertThat(result.deactivatedCount()).isEqualTo(1);
        List<Program> programs = programsOf(facility.getFacilityId());
        Program cha = programs.stream().filter(p -> "차담".equals(p.getProgramName())).findFirst().orElseThrow();
        assertThat(cha.isActive()).isFalse();
        Program sup = programs.stream().filter(p -> "숲길명상".equals(p.getProgramName())).findFirst().orElseThrow();
        assertThat(sup.isActive()).isTrue();
    }

    private List<Program> programsOf(String facilityId) {
        // findSelectableByFacility는 VERIFIED/MANUAL만 보므로, source_key로 직접 조회한다.
        return List.of("숲길명상", "차담", "차담 등").stream()
                .map(name -> normalizedSourceKey(facilityId, name))
                .map(programMapper::findBySourceKey)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
    }

    private String normalizedSourceKey(String facilityId, String name) {
        return new ProgramParsingServiceImpl().buildSourceKey(facilityId, normalize(name));
    }

    private String normalize(String name) {
        return name.replaceAll("\\s+", "").toLowerCase();
    }
}
