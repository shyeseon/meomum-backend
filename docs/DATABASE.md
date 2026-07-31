# DB 설계 원칙

> PostgreSQL 18 · 35개 테이블
> DDL 정본은 `mumeom_schema_v4.sql`, 적용 상태는 `backend/src/main/resources/db/migration/`

---

## 1. FK 정책

세 갈래로 나뉜다. **의도적인 설계이므로 임의로 바꾸지 않는다.**

```
users.user_id 참조         FK 설정, ON DELETE 없음
사용자 영역 내부 소유관계    FK + ON DELETE CASCADE
수집·큐레이션 영역 참조      FK 없음 (논리 참조)
```

### users 참조 — FK, ON DELETE 없음

탈퇴 파기는 `account_deletion_jobs`가 순서대로 수행한다. CASCADE로 뭉뚱그리면 어디까지 지워졌는지 감사할 수 없고, 오브젝트 스토리지·캐시·푸시 토큰 등 DB 밖 데이터가 남는다.

FK를 걸어두면 파기 순서가 틀렸을 때 DB가 막아준다.

### 사용자 영역 내부 — FK + CASCADE

```
trips → trip_itinerary_items → course_records
trips → trip_records
trips → trip_survey_responses → trip_survey_answers
trip_reports → report_details
```

여행 삭제는 사용자의 명시적 행위이고 하위 데이터가 남을 이유가 없다. DB가 공짜로 해주는 일을 애플리케이션이 다시 만들지 않는다.

### 수집·큐레이션 영역 — FK 없음

```
trip_itinerary_items.program_id  →  programs
trip_itinerary_items.facility_id →  facilities
programs.facility_id             →  facilities
facilities.thema_cd              →  wellness_thema_codes
trips.template_id                →  course_templates
bookmarks.target_id              →  facilities / programs
```

**이유** — 이 데이터는 외부 API 재수집과 큐레이션 변경이 잦다. FK가 있으면 배치가 사용자 기록에 발이 묶인다.

**대신 지켜야 할 것 세 가지**

```
1. 인덱스   논리 참조 컬럼에는 예외 없이 인덱스를 만든다
2. 검증     생성 시 원본 존재 + is_active + source_kind 확인
3. 스냅샷   표시 정보를 함께 저장한다
```

```sql
-- trip_itinerary_items 의 스냅샷 컬럼
title_snapshot           원본 프로그램명
facility_name_snapshot   원본 시설명
address_snapshot         주소
wellness_type_snapshot   유형
```

원본이 사라지거나 이름이 바뀌어도 과거 일정과 리포트가 깨지지 않는다.

### user_id 비정규화

`course_records`는 `itinerary_item → trip → user`로 도달할 수 있지만 `user_id`를 직접 갖는다.

```
이유 1  MY의 "내 셋로그"는 여행을 가로질러 기록을 모은다 — JOIN 없이 조회
이유 2  개인정보 파기 시 user_id 하나로 전 테이블 대상 특정
```

---

## 2. 명명 규칙

PostgreSQL은 따옴표 없는 식별자를 소문자로 접는다. **전 식별자를 snake_case 소문자로 통일한다.**

| 구분 | 규칙 | 예시 |
|---|---|---|
| 테이블 | snake_case 복수형 | `course_records` |
| 컬럼 | snake_case | `score_mental_calm` |
| 불리언 | `is_` / `needs_` / `has_` 접두 | `is_current`, `needs_reservation` |
| PK | `pk_{테이블}` | `pk_users` |
| FK | `fk_{자식}_{부모}` | `fk_trips_users` |
| 인덱스 | `ix_{테이블}_{용도}` | `ix_trips_user_status` |
| 유니크 | `ux_` 접두 | `ux_users_email_active` |
| CHECK | `ck_{테이블}_{내용}` | `ck_course_records_score` |

`_yn` 접미 컬럼은 쓰지 않는다. `CHAR(1) 'Y'/'N'` 대신 `BOOLEAN`이다.

---

## 3. 타입 규칙

| 용도 | 타입 | 비고 |
|---|---|---|
| 서로게이트 키 | `char(26)` | ULID. 애플리케이션 생성 |
| 이벤트 시각 | `timestamptz` | UTC 저장, 표시 시 KST |
| 체감 날짜 | `date` | 로컬 기준. 변환 대상 아님 |
| 플래그 | `boolean` | |
| 점수(0~100) | `smallint` | CHECK 필수 |
| 환산 점수 | `numeric(5,2)` | |
| 좌표 | `numeric(13,10)` | |
| 유연 데이터 | `jsonb` | |

### 시각과 날짜의 구분이 중요하다

```
timestamptz   created_at, recorded_at, sent_at, agreed_at
date          record_date, log_date, start_date, end_date
```

"6월 22일의 컨디션"은 사용자가 인식하는 날짜 그대로여야 한다. `timestamptz`로 만들면 자정 근처 기록이 하루 밀리고, 연속 기록(streak) 계산이 어긋난다.

### ULID를 쓰는 이유

```
시간순 정렬이 된다        → 인덱스 지역성이 좋다
규모가 노출되지 않는다     → AUTO_INCREMENT는 가입자 수가 드러난다
애플리케이션이 생성한다    → INSERT 전에 ID를 알 수 있다
```

---

## 4. 부분 인덱스

PostgreSQL의 강점이다. 조건에 맞는 행만 색인해 인덱스 크기를 유지한다.

```sql
-- 활성 계정만 이메일 중복 차단. 탈퇴 계정은 인덱스 제외 → 원본 이메일 보존
CREATE UNIQUE INDEX ux_users_email_active
    ON users (lower(email)) WHERE deleted_at IS NULL;

-- 사용자당 현재 유형 1건을 DB가 보장
CREATE UNIQUE INDEX ux_wtr_user_current
    ON wellness_type_results (user_id) WHERE is_current;

-- 동일 여행 리포트 중복 생성 차단
CREATE UNIQUE INDEX ux_rgj_active
    ON report_generation_jobs (trip_id) WHERE status IN ('PENDING','GENERATING');

-- 미확인 알림만. 읽은 알림이 쌓여도 인덱스가 커지지 않음
CREATE INDEX ix_notifications_unread
    ON notifications (user_id, created_at DESC)
    WHERE read_at IS NULL AND status = 'SENT';
```

**애플리케이션에만 의존하던 규칙을 DB로 올린 것들이다.** 재검사 시 기존 유형을 `false`로 바꾸는 걸 깜빡해도 DB가 막는다.

---

## 5. 테이블 구성

### 마스터 (6)

| 테이블 | 설명 |
|---|---|
| `wellness_thema_codes` | TourAPI 테마코드 사전 |
| `emotion_tags` | 감정 태그 12종 (Russell 모델) |
| `effect_categories` | 프로그램 효과 코드 |
| `policy_versions` | 약관 원문·버전 |
| `survey_definitions` | 설문 버전·채점 설정 |
| `survey_questions` | 문항 |

### 수집 (4)

`facilities` · `programs` · `program_effects` · `api_sync_log`

`facilities`는 **API 미러 컬럼 + 큐레이션 컬럼 이중 구조**다.

```
API 미러     배치가 갱신
            facility_name, base_addr, tel, overview, use_time, ...

큐레이션     수작업. 배치가 절대 건드리지 않음
            wellness_type, is_type_confirmed, is_gov_certified,
            is_curated, tags
```

### 큐레이션 (2)

`course_templates` · `template_items`

### 사용자 (23)

| 테이블 | 설명 |
|---|---|
| `users` | 계정. 논리 삭제 |
| `refresh_tokens` | Rotation·재사용 감지 |
| `user_consents` | 동의 이력 |
| `notifications` | 알림 (잠금·멱등 포함) |
| `wellness_type_results` | 유형 결과 + 버전 스냅샷 |
| `daily_wellness` | 일별 컨디션 |
| `trips` | 여행 |
| `trip_itinerary_items` | 일정 타임라인 (코스+장소 통합) |
| `course_records` | 코스 전/후 4축 |
| `course_record_emotions` | 코스 기록 감정 태그 |
| `trip_records` | 여행 전/후 4축 |
| `trip_survey_responses` | 회복 경험 설문 응답 |
| `trip_survey_answers` | 문항별 응답 |
| `setlogs` / `setlog_emotions` | 순간 기록 |
| `record_local_assets` | 기기 로컬 사진 등록부 |
| `bookmarks` | 찜 |
| `report_generation_jobs` | 리포트 생성 작업 |
| `trip_reports` / `report_details` | 리포트 |
| `shared_records` / `shared_record_reports` | 공개 기록·신고 |
| `account_deletion_jobs` | 탈퇴 파기 작업 |

---

## 6. 자주 틀리는 컬럼명

이전 버전에서 이름이 바뀐 것들이다.

```
score_body      →  score_body_relaxation
score_mind      →  score_mental_calm
score_energy    →  score_vitality
score_refresh   →  score_recovery_sense

trip_courses    →  trip_itinerary_items    (코스+장소 통합)
trip_places     →  trip_itinerary_items
healing_surveys →  trip_survey_responses   (전/후 분리)

profile_image_url →  profile_image_object_key
```

---

## 7. 다중값 금지

한 컬럼에 콤마로 여러 값을 담지 않는다.

```
금지: course_records.emotion_tags = 'CALM,LIGHT'
사용: course_record_emotions 테이블에 행 2개
```

**이유** — 문자열 LIKE 검색은 인덱스를 못 타고, "평온"과 "평온함"이 부분일치로 잘못 걸린다. 피드의 감정 필터와 시설별 감정 집계가 이 조회에 의존한다.

---

## 8. 마이그레이션

Flyway. 파일명 규칙은 다음과 같다.

```
V{버전}__{설명}.sql

V1__init_schema.sql
V2__add_program_effects.sql
V3__alter_users_add_push_enabled.sql
```

**규칙**

```
1. 적용된 마이그레이션 파일은 수정하지 않는다. 새 파일을 추가한다
2. 스키마를 바꾸는 커밋에는 마이그레이션 파일이 반드시 포함된다
3. DROP COLUMN은 두 단계로 나눈다
   V(n)   코드에서 사용 중단
   V(n+1) 컬럼 제거 (배포 후)
4. 운영 데이터가 있는 테이블에 NOT NULL 컬럼을 추가할 때는
   DEFAULT를 함께 지정한다
```

---

## 9. 쿼리 작성 규칙

```sql
-- 사용자 조회에는 항상 deleted_at 조건
SELECT ... FROM users WHERE user_id = #{userId} AND deleted_at IS NULL;

-- SELECT * 금지. 컬럼 명시
SELECT user_id, nickname, created_at FROM users ...;

-- 시설·프로그램 조회에는 노출 조건
WHERE is_active AND is_type_confirmed              -- 시설
WHERE is_active AND source_kind IN ('VERIFIED','MANUAL')  -- 담기 가능 프로그램

-- 피드 조회에는 동의 확인 JOIN
JOIN user_consents uc ON uc.user_id = sr.user_id
 AND uc.consent_type = 'SHARE' AND uc.is_agreed AND uc.withdrawn_at IS NULL
```

---

## 10. UPSERT 패턴

### 시설 동기화

```sql
INSERT INTO facilities (content_id, facility_name, base_addr, ...)
VALUES (...)
ON CONFLICT (content_id) DO UPDATE SET
    facility_name = EXCLUDED.facility_name,
    base_addr     = EXCLUDED.base_addr,
    ...,
    last_seen_at  = now(),
    updated_at    = now();
    -- wellness_type, is_type_confirmed, is_gov_certified,
    -- is_curated, tags 는 SET 대상에서 제외
```

### 프로그램 파싱

**DELETE 후 재삽입하지 않는다.** `program_id`가 바뀌면 북마크·일정 참조가 끊어진다.

```sql
INSERT INTO programs (program_id, facility_id, source_key, ...)
VALUES (...)
ON CONFLICT (source_key) DO UPDATE SET
    program_name     = EXCLUDED.program_name,
    parse_confidence = EXCLUDED.parse_confidence,
    last_seen_at     = now();

-- 이번 배치에서 발견되지 않은 건은 비활성화만
UPDATE programs SET is_active = false
 WHERE facility_id = #{facilityId}
   AND source_kind = 'PARSED'
   AND last_seen_at < #{batchStartedAt};
```

`source_key = sha256(facility_id + "|" + normalized_name)`
