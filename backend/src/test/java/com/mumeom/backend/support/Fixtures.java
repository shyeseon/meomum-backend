package com.mumeom.backend.support;

import com.mumeom.backend.common.id.Ulid;
import com.mumeom.backend.domain.account.entity.User;
import com.mumeom.backend.domain.catalog.entity.Facility;
import com.mumeom.backend.domain.record.entity.CourseRecord;
import com.mumeom.backend.domain.record.entity.TripRecord;
import com.mumeom.backend.domain.report.entity.ReportGenerationJob;
import com.mumeom.backend.domain.survey.entity.TripSurveyResponse;
import com.mumeom.backend.domain.trip.entity.Trip;
import com.mumeom.backend.domain.trip.entity.TripItineraryItem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * 테스트 전용 가데이터 빌더. 실제 사용자 데이터를 복사하지 않는다 (docs/TESTING.md 5절).
 */
public final class Fixtures {

    private Fixtures() {
    }

    public static User user() {
        String id = Ulid.generate();
        return User.newSignup(id, "user-" + id + "@example.test", "테스트유저", "dummy-hash");
    }

    public static Facility facilityWithExpGuide(String contentId, String expGuideRaw) {
        return facilityWithExpGuide(contentId, expGuideRaw, "매주 월요일 휴무", "테스트 시설입니다.");
    }

    public static Facility facilityWithExpGuide(String contentId, String expGuideRaw, String restDate,
                                                  String overview) {
        return new Facility(Ulid.generate(), contentId, "12", "테스트 치유센터", "TH01",
                "경기도 어딘가", null, null, "41", "41111", BigDecimal.ONE, BigDecimal.ONE,
                null, null, null, overview, "09:00~18:00", restDate,
                "가능", expGuideRaw, Instant.now(), true, Instant.now(),
                null, false, false, null, false, null, true, Instant.now(), null);
    }

    public static Trip trip(String userId) {
        return new Trip(Ulid.generate(), userId, "축령산 숲치유", null, "경기",
                null, null, LocalDate.of(2026, 6, 13), LocalDate.of(2026, 6, 14),
                "COMPLETED", "FOREST", "MANUAL", Instant.now(), null);
    }

    public static TripItineraryItem programItem(String tripId, String userId, int dayNo, int displayOrder,
                                                  String title) {
        return new TripItineraryItem(Ulid.generate(), tripId, userId, "PROGRAM", dayNo, null, null,
                displayOrder, title, "경기도 어딘가", "테스트 치유센터", "FOREST", null, null,
                null, null, null, Instant.now());
    }

    public static CourseRecord courseRecord(String userId, String tripId, String itineraryItemId, String phase,
                                              int body, int mental, int vitality, int recovery) {
        return new CourseRecord(Ulid.generate(), userId, tripId, itineraryItemId, phase,
                (short) body, (short) mental, (short) vitality, (short) recovery,
                null, null, "v1", Instant.now());
    }

    public static TripRecord tripRecord(String userId, String tripId, String phase,
                                         int body, int mental, int vitality, int recovery) {
        return new TripRecord(Ulid.generate(), userId, tripId, phase,
                (short) body, (short) mental, (short) vitality, (short) recovery,
                null, null, "v1", Instant.now());
    }

    /** 여행 전(기대) 설문: anticipationScore만 채운다 — ck_tsr_phase_score 제약. */
    public static TripSurveyResponse beforeSurvey(String userId, String tripId, BigDecimal anticipationScore) {
        return new TripSurveyResponse(Ulid.generate(), userId, tripId, Ulid.generate(), "BEFORE", "v1", "v1",
                anticipationScore, null, null, null, null, null, "{}", Instant.now());
    }

    /** 여행 후 설문: 몰입·교류·회상·전반 점수를 채운다 — ck_tsr_phase_score 제약. */
    public static TripSurveyResponse afterSurvey(String userId, String tripId, BigDecimal immersion,
                                                  BigDecimal social, BigDecimal reminiscence, BigDecimal overall) {
        return new TripSurveyResponse(Ulid.generate(), userId, tripId, Ulid.generate(), "AFTER", "v1", "v1",
                null, immersion, social, reminiscence, overall, null, "{}", Instant.now());
    }

    public static ReportGenerationJob pendingJob(String tripId, String userId) {
        return ReportGenerationJob.newRequest(Ulid.generate(), tripId, userId, "hash-" + Ulid.generate());
    }
}
