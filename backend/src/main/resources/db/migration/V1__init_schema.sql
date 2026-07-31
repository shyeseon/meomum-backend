-- =====================================================================
--  머뭄(Mumeom) — 웰니스 여행 기록·회복 리포트 서비스
--  PostgreSQL DDL  v4.0
--  기준 : DB설계서 v3.0 + 검토 판정서(REVIEW_DECISIONS.md) P0·P1 반영
--  대상 : PostgreSQL 18
--
--  [v3.0 → v4.0 주요 변경]
--   B-2  trip_courses + trip_places → trip_itinerary_items 통합
--   C-1  healing_surveys → trip_survey_responses / trip_survey_answers 분리
--        (여행 전 기대회복 4문항 + 여행 후 9문항)
--   C-2  4축 컬럼명 정밀화 (score_body → score_body_relaxation 등)
--   C-3  survey_definitions 신규 (설문 버전·채점 설정)
--   B-1  FK 정책 재정의 (아래 참조)
--   B-4  여행 상태에서 REPORTED 제거, DRAFT·CANCELLED 추가
--   A-1  민감정보·위치·AI 처리 동의 추가, policy_versions 신규
--   F-2  effect_categories / program_effects 신규
--   D-1  programs 안정 키(source_key) 도입
--   B-3  report_generation_jobs 신규
--   E-2  refresh_tokens 신규
--   E-5  profile_image_url → profile_image_object_key, record_local_assets 신규
--   D-3  account_deletion_jobs 신규
--
--  [FK 정책]
--   users.user_id 참조        FK, ON DELETE 없음 (명시적 파기 배치)
--   사용자 영역 내부 소유관계   FK + ON DELETE CASCADE
--   수집·큐레이션 영역 참조     FK 없음 (논리 참조 + 스냅샷 + 인덱스)
--
--  [기록 사진]
--   원본은 사용자 기기에만 저장. 서버는 참조 키만 보관.
--   외부 AI API로 사진을 전송하지 않음.
-- =====================================================================

SET client_encoding = 'UTF8';
SET timezone = 'UTC';


-- =====================================================================
--  1. 마스터 영역
-- =====================================================================

-- 1-1. 웰니스 테마코드 사전 --------------------------------------------
CREATE TABLE wellness_thema_codes (
    thema_cd        varchar(10)  NOT NULL,
    thema_name      varchar(50),
    display_order   integer      NOT NULL DEFAULT 0,
    is_active       boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_wellness_thema_codes PRIMARY KEY (thema_cd)
);
COMMENT ON TABLE wellness_thema_codes IS '웰니스 테마코드 사전 (TourAPI wellnessThemaCd). 시설 기준 N:1';


-- 1-2. 감정 태그 마스터 -------------------------------------------------
CREATE TABLE emotion_tags (
    tag_code        varchar(20)  NOT NULL,
    tag_name        varchar(20)  NOT NULL,
    valence         varchar(10)  NOT NULL,
    arousal         varchar(10)  NOT NULL,
    icon            varchar(20),
    display_order   integer      NOT NULL DEFAULT 0,
    is_active       boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_emotion_tags PRIMARY KEY (tag_code),
    CONSTRAINT ck_emotion_tags_valence CHECK (valence IN ('POSITIVE','NEGATIVE')),
    CONSTRAINT ck_emotion_tags_arousal CHECK (arousal IN ('HIGH','LOW'))
);
COMMENT ON TABLE emotion_tags IS '감정 태그 마스터 (Russell 감정 원형 모델: 긍부정 x 각성도)';


-- 1-3. 효과 카테고리 마스터 [F-2] ---------------------------------------
CREATE TABLE effect_categories (
    effect_code     varchar(20)  NOT NULL,
    effect_name     varchar(30)  NOT NULL,
    description     varchar(200),
    display_order   integer      NOT NULL DEFAULT 0,
    is_active       boolean      NOT NULL DEFAULT true,
    CONSTRAINT pk_effect_categories PRIMARY KEY (effect_code)
);
COMMENT ON TABLE effect_categories IS '프로그램 효과 코드. 추천 로직의 매칭 축';


-- 1-4. 약관 문서 버전 [A-1] ---------------------------------------------
CREATE TABLE policy_versions (
    policy_version_id  char(26)      NOT NULL,
    consent_type       varchar(20)   NOT NULL,
    version            varchar(20)   NOT NULL,
    title              varchar(200)  NOT NULL,
    content            text          NOT NULL,
    content_hash       varchar(64)   NOT NULL,
    is_required        boolean       NOT NULL DEFAULT false,
    effective_from     timestamptz   NOT NULL,
    effective_to       timestamptz,
    created_at         timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_policy_versions PRIMARY KEY (policy_version_id),
    CONSTRAINT ux_policy_versions UNIQUE (consent_type, version),
    CONSTRAINT ck_policy_versions_type CHECK (consent_type IN
        ('TERMS','PRIVACY','SENSITIVE_HEALTH','AI_PROCESSING','LOCATION','SHARE','MARKETING'))
);
COMMENT ON TABLE policy_versions IS '약관 원문 보관. 분쟁 시 사용자가 동의한 문구를 입증';


-- 1-5. 설문 정의 [C-3] ---------------------------------------------------
CREATE TABLE survey_definitions (
    survey_id          char(26)      NOT NULL,
    survey_kind        varchar(20)   NOT NULL,
    survey_phase       varchar(10),
    version            varchar(20)   NOT NULL,
    scoring_version    varchar(20)   NOT NULL,
    scoring_config     jsonb,
    status             varchar(10)   NOT NULL DEFAULT 'DRAFT',
    effective_from     timestamptz,
    effective_to       timestamptz,
    source_ref         varchar(300),
    created_at         timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_survey_definitions PRIMARY KEY (survey_id),
    CONSTRAINT ux_survey_definitions UNIQUE (survey_kind, survey_phase, version),
    CONSTRAINT ck_survey_definitions_kind CHECK (survey_kind IN
        ('WELLNESS_TYPE','COURSE_STATE','TRIP_STATE','TRIP_HEALING')),
    CONSTRAINT ck_survey_definitions_phase CHECK (
        survey_phase IS NULL OR survey_phase IN ('BEFORE','AFTER')),
    CONSTRAINT ck_survey_definitions_status CHECK (status IN ('DRAFT','ACTIVE','RETIRED'))
);
COMMENT ON COLUMN survey_definitions.scoring_config IS '유형별 최대점수·정규화 계수 등. 코드 상수로 두면 과거 결과 재현 불가';
COMMENT ON COLUMN survey_definitions.source_ref IS '참고 문헌. 검증된 척도의 재구성임을 명시';


-- 1-6. 설문 문항 ---------------------------------------------------------
CREATE TABLE survey_questions (
    question_id     char(26)      NOT NULL,
    survey_id       char(26)      NOT NULL,
    question_code   varchar(40)   NOT NULL,
    dimension_code  varchar(30),
    question_text   varchar(300)  NOT NULL,
    scale_min       smallint      NOT NULL,
    scale_max       smallint      NOT NULL,
    options_json    jsonb,
    display_order   integer       NOT NULL DEFAULT 0,
    is_active       boolean       NOT NULL DEFAULT true,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_survey_questions PRIMARY KEY (question_id),
    CONSTRAINT ux_survey_questions UNIQUE (survey_id, question_code),
    CONSTRAINT ck_survey_questions_scale CHECK (scale_max > scale_min)
);
COMMENT ON COLUMN survey_questions.options_json IS '선택지별 유형·배점. 웰니스 유형 설문에만 사용';
COMMENT ON COLUMN survey_questions.dimension_code IS 'BODY_RELAXATION/MENTAL_CALM/VITALITY/RECOVERY_SENSE, ANTICIPATION/IMMERSION/SOCIAL/REMINISCENCE';

CREATE INDEX ix_survey_questions_survey ON survey_questions (survey_id, display_order);


-- =====================================================================
--  2. 수집 영역 (TourAPI 배치) — FK 미설정
-- =====================================================================

-- 2-1. 웰니스 시설 --------------------------------------------------------
CREATE TABLE facilities (
    facility_id         char(26)      NOT NULL,
    -- API 미러
    content_id          varchar(20)   NOT NULL,
    content_type_id     varchar(5),
    facility_name       varchar(100)  NOT NULL,
    thema_cd            varchar(10),
    base_addr           varchar(200),
    detail_addr         varchar(100),
    zip_cd              varchar(10),
    ldong_regn_cd       varchar(5),
    ldong_signgu_cd     varchar(5),
    map_x               numeric(13,10),
    map_y               numeric(13,10),
    first_image         varchar(500),
    first_image2        varchar(500),
    cpyrht_div_cd       varchar(10),
    tel                 varchar(50),
    overview            text,
    use_time            varchar(300),
    rest_date           varchar(300),
    parking             varchar(100),
    exp_guide_raw       text,
    api_mdfcn_at        timestamptz,
    api_mdfcn_raw       varchar(20),
    is_shown            boolean       NOT NULL DEFAULT true,
    last_seen_at        timestamptz,
    -- 큐레이션 (동기화 배치 갱신 금지)
    wellness_type       varchar(10),
    is_type_confirmed   boolean       NOT NULL DEFAULT false,
    is_gov_certified    boolean       NOT NULL DEFAULT false,
    certified_year      integer,
    is_curated          boolean       NOT NULL DEFAULT false,
    tags                varchar(200),
    -- 공통
    is_active           boolean       NOT NULL DEFAULT true,
    created_at          timestamptz   NOT NULL DEFAULT now(),
    updated_at          timestamptz,
    CONSTRAINT pk_facilities PRIMARY KEY (facility_id),
    CONSTRAINT ux_facilities_content UNIQUE (content_id),
    CONSTRAINT ck_facilities_type CHECK (
        wellness_type IS NULL OR wellness_type IN ('FOREST','WATER','INNER','ACTIVITY'))
);
COMMENT ON TABLE facilities IS 'API 미러 + 큐레이션 이중 구조. UPSERT 시 큐레이션 컬럼은 SET 대상에서 제외';

CREATE INDEX ix_facilities_type_region ON facilities (wellness_type, ldong_regn_cd)
    WHERE is_type_confirmed AND is_active;
CREATE INDEX ix_facilities_thema ON facilities (thema_cd, ldong_regn_cd) WHERE is_active;
CREATE INDEX ix_facilities_certified ON facilities (is_gov_certified, wellness_type) WHERE is_active;


-- 2-2. 웰니스 프로그램 [D-1] ------------------------------------------------
CREATE TABLE programs (
    program_id          char(26)      NOT NULL,
    facility_id         char(26)      NOT NULL,
    source_key          varchar(64)   NOT NULL,
    program_name        varchar(100)  NOT NULL,
    normalized_name     varchar(100)  NOT NULL,
    wellness_type       varchar(10),
    display_category    varchar(30),
    duration_type       varchar(10),
    duration_min        integer,
    needs_reservation   boolean       NOT NULL DEFAULT false,
    description         varchar(500),
    thumbnail_url       varchar(500),
    homepage_url        varchar(500),
    reservation_url     varchar(500),
    price_text          varchar(200),
    difficulty          varchar(10),
    -- 파싱 이력
    source_kind         varchar(10)   NOT NULL DEFAULT 'PARSED',
    parse_confidence    numeric(3,2),
    parser_version      varchar(20),
    raw_source_text     text,
    last_seen_at        timestamptz,
    is_active           boolean       NOT NULL DEFAULT true,
    created_at          timestamptz   NOT NULL DEFAULT now(),
    updated_at          timestamptz,
    CONSTRAINT pk_programs PRIMARY KEY (program_id),
    CONSTRAINT ux_programs_source_key UNIQUE (source_key),
    CONSTRAINT ck_programs_source CHECK (source_kind IN ('PARSED','VERIFIED','MANUAL')),
    CONSTRAINT ck_programs_duration CHECK (duration_min IS NULL OR duration_min > 0),
    CONSTRAINT ck_programs_durtype CHECK (duration_type IS NULL OR duration_type IN ('DAY','STAY')),
    CONSTRAINT ck_programs_difficulty CHECK (difficulty IS NULL OR difficulty IN ('EASY','NORMAL','HARD')),
    CONSTRAINT ck_programs_confidence CHECK (parse_confidence IS NULL OR parse_confidence BETWEEN 0 AND 1)
);
COMMENT ON COLUMN programs.source_key IS 'hash(facility_id + normalized_name). 재파싱 시 program_id 유지를 위한 안정 키';
COMMENT ON COLUMN programs.source_kind IS 'PARSED(자동)/VERIFIED(검수완료)/MANUAL. VERIFIED·MANUAL만 코스 담기 노출';

CREATE INDEX ix_programs_facility ON programs (facility_id) WHERE is_active;


-- 2-3. 프로그램 효과 [F-2] --------------------------------------------------
CREATE TABLE program_effects (
    program_id      char(26)      NOT NULL,
    effect_code     varchar(20)   NOT NULL,
    weight          numeric(3,2)  NOT NULL DEFAULT 1.00,
    is_primary      boolean       NOT NULL DEFAULT false,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_program_effects PRIMARY KEY (program_id, effect_code),
    CONSTRAINT ck_program_effects_weight CHECK (weight BETWEEN 0 AND 1)
);
COMMENT ON TABLE program_effects IS 'MVP에서는 is_primary=true 1건만 채움. 구조를 미리 두어 마이그레이션 회피';

CREATE INDEX ix_program_effects_effect ON program_effects (effect_code);
CREATE UNIQUE INDEX ux_program_effects_primary ON program_effects (program_id) WHERE is_primary;


-- 2-4. API 동기화 이력 -------------------------------------------------------
CREATE TABLE api_sync_log (
    sync_id         char(26)      NOT NULL,
    sync_kind       varchar(20)   NOT NULL,
    total_cnt       integer,
    inserted_cnt    integer,
    updated_cnt     integer,
    deactivated_cnt integer,
    failed_cnt      integer,
    status          varchar(10)   NOT NULL,
    error_msg       varchar(1000),
    started_at      timestamptz   NOT NULL,
    ended_at        timestamptz,
    CONSTRAINT pk_api_sync_log PRIMARY KEY (sync_id),
    CONSTRAINT ck_api_sync_log_kind CHECK (sync_kind IN ('LIST','DETAIL_INTRO','DETAIL_COMMON','PARSE_PROGRAM')),
    CONSTRAINT ck_api_sync_log_status CHECK (status IN ('SUCCESS','PARTIAL','FAILED'))
);


-- =====================================================================
--  3. 큐레이션 영역 — FK 미설정
-- =====================================================================

CREATE TABLE course_templates (
    template_id      char(26)      NOT NULL,
    title            varchar(100)  NOT NULL,
    wellness_type    varchar(10)   NOT NULL,
    region_name      varchar(50),
    ldong_regn_cd    varchar(5),
    duration_nights  integer       NOT NULL DEFAULT 0,
    cover_image_url  varchar(500),
    description      varchar(500),
    is_active        boolean       NOT NULL DEFAULT true,
    created_at       timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_course_templates PRIMARY KEY (template_id),
    CONSTRAINT ck_course_templates_type CHECK (wellness_type IN ('FOREST','WATER','INNER','ACTIVITY')),
    CONSTRAINT ck_course_templates_nights CHECK (duration_nights >= 0)
);

CREATE TABLE template_items (
    item_id      char(26)      NOT NULL,
    template_id  char(26)      NOT NULL,
    item_type    varchar(20)   NOT NULL DEFAULT 'PROGRAM',
    day_no       integer       NOT NULL,
    start_time   time,
    item_name    varchar(100)  NOT NULL,
    program_id   char(26),
    display_order integer      NOT NULL DEFAULT 0,
    CONSTRAINT pk_template_items PRIMARY KEY (item_id),
    CONSTRAINT ck_template_items_day CHECK (day_no >= 1),
    CONSTRAINT ck_template_items_order CHECK (display_order >= 0)
);

CREATE INDEX ix_template_items_tpl ON template_items (template_id, day_no, display_order);


-- =====================================================================
--  4. 사용자 영역
-- =====================================================================

-- 4-1. 사용자 [E-5] -----------------------------------------------------------
CREATE TABLE users (
    user_id                   char(26)      NOT NULL,
    email                     varchar(100)  NOT NULL,
    nickname                  varchar(50)   NOT NULL,
    password_hash             varchar(255)  NOT NULL,
    password_algo             varchar(20)   NOT NULL DEFAULT 'ARGON2ID',
    profile_image_object_key  varchar(200),
    bio                       varchar(300),
    home_region_cd            varchar(5),
    push_enabled              boolean       NOT NULL DEFAULT true,
    email_verified_at         timestamptz,
    last_login_at             timestamptz,
    created_at                timestamptz   NOT NULL DEFAULT now(),
    updated_at                timestamptz,
    deleted_at                timestamptz,
    CONSTRAINT pk_users PRIMARY KEY (user_id),
    CONSTRAINT ck_users_algo CHECK (password_algo IN ('ARGON2ID','BCRYPT'))
);
COMMENT ON COLUMN users.profile_image_object_key IS 'URL이 아닌 오브젝트 키. CDN 도메인·서명 방식 변경에 영향받지 않음';
COMMENT ON COLUMN users.deleted_at IS '조회 시 WHERE deleted_at IS NULL 필수. 물리 삭제는 account_deletion_jobs가 수행';

CREATE UNIQUE INDEX ux_users_email_active ON users (lower(email)) WHERE deleted_at IS NULL;


-- 4-2. Refresh Token [E-2] ------------------------------------------------------
CREATE TABLE refresh_tokens (
    token_id        char(26)      NOT NULL,
    user_id         char(26)      NOT NULL,
    token_hash      varchar(64)   NOT NULL,
    device_label    varchar(100),
    user_agent      varchar(300),
    ip_address      inet,
    issued_at       timestamptz   NOT NULL DEFAULT now(),
    expires_at      timestamptz   NOT NULL,
    rotated_at      timestamptz,
    revoked_at      timestamptz,
    revoke_reason   varchar(20),
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (token_id),
    CONSTRAINT fk_refresh_tokens_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT ck_refresh_tokens_reason CHECK (revoke_reason IS NULL OR revoke_reason IN
        ('LOGOUT','ROTATED','REUSE_DETECTED','PASSWORD_CHANGED','WITHDRAWN','EXPIRED'))
);
COMMENT ON TABLE refresh_tokens IS '원문 저장 금지(해시만). Rotation 시 기존 토큰 즉시 무효화, 재사용 감지 시 전체 폐기';

CREATE INDEX ix_refresh_tokens_active ON refresh_tokens (user_id, expires_at)
    WHERE revoked_at IS NULL;


-- 4-3. 약관 동의 이력 [A-1] --------------------------------------------------------
CREATE TABLE user_consents (
    consent_id         char(26)      NOT NULL,
    user_id            char(26)      NOT NULL,
    consent_type       varchar(20)   NOT NULL,
    policy_version     varchar(20)   NOT NULL,
    policy_hash        varchar(64),
    is_required        boolean       NOT NULL DEFAULT false,
    is_agreed          boolean       NOT NULL,
    collection_channel varchar(20)   NOT NULL DEFAULT 'SIGNUP',
    agreed_at          timestamptz   NOT NULL DEFAULT now(),
    withdrawn_at       timestamptz,
    CONSTRAINT pk_user_consents PRIMARY KEY (consent_id),
    CONSTRAINT fk_user_consents_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_user_consents UNIQUE (user_id, consent_type, policy_version),
    CONSTRAINT ck_user_consents_type CHECK (consent_type IN
        ('TERMS','PRIVACY','SENSITIVE_HEALTH','AI_PROCESSING','LOCATION','SHARE','MARKETING')),
    CONSTRAINT ck_user_consents_channel CHECK (collection_channel IN
        ('SIGNUP','SETTINGS','REPORT_FLOW','SHARE_FLOW'))
);
COMMENT ON COLUMN user_consents.consent_type IS 'SENSITIVE_HEALTH=건강 민감정보(필수), AI_PROCESSING=리포트 생성 위탁(필수), LOCATION=주변 검색(선택), SHARE=회복 기록 공개(선택)';

CREATE INDEX ix_user_consents_valid ON user_consents (user_id, consent_type)
    WHERE withdrawn_at IS NULL AND is_agreed;


-- 4-4. 알림 [D-2] ------------------------------------------------------------------
CREATE TABLE notifications (
    notification_id  char(26)      NOT NULL,
    user_id          char(26)      NOT NULL,
    noti_type        varchar(20)   NOT NULL,
    title            varchar(100)  NOT NULL,
    body             varchar(300),
    reference_id     char(26),
    idempotency_key  varchar(100)  NOT NULL,
    status           varchar(10)   NOT NULL DEFAULT 'PENDING',
    scheduled_at     timestamptz,
    attempt_count    integer       NOT NULL DEFAULT 0,
    next_retry_at    timestamptz,
    locked_at        timestamptz,
    locked_by        varchar(50),
    sent_at          timestamptz,
    read_at          timestamptz,
    error_code       varchar(30),
    created_at       timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_notifications PRIMARY KEY (notification_id),
    CONSTRAINT fk_notifications_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_notifications_idem UNIQUE (idempotency_key),
    CONSTRAINT ck_notifications_type CHECK (noti_type IN
        ('TRIP_PRE_SURVEY','COURSE_LOG','TRIP_POST_SURVEY','HEALING_SURVEY','REPORT_READY')),
    CONSTRAINT ck_notifications_status CHECK (status IN
        ('PENDING','SENDING','SENT','FAILED','CANCELLED'))
);
COMMENT ON COLUMN notifications.idempotency_key IS '여행 일정 변경 시 재생성 판별. 중복 발송 차단';
COMMENT ON COLUMN notifications.locked_by IS '멀티 인스턴스 스케줄러 대응. SELECT ... FOR UPDATE SKIP LOCKED와 병행';

CREATE INDEX ix_notifications_dispatch ON notifications (scheduled_at)
    WHERE status = 'PENDING';
CREATE INDEX ix_notifications_unread ON notifications (user_id, created_at DESC)
    WHERE read_at IS NULL AND status = 'SENT';


-- 4-5. 웰니스 유형 결과 [A-3] ---------------------------------------------------------
CREATE TABLE wellness_type_results (
    result_id          char(26)      NOT NULL,
    user_id            char(26)      NOT NULL,
    survey_id          char(26)      NOT NULL,
    wellness_type      varchar(10)   NOT NULL,
    score_forest       numeric(5,2)  NOT NULL,
    score_water        numeric(5,2)  NOT NULL,
    score_inner        numeric(5,2)  NOT NULL,
    score_activity     numeric(5,2)  NOT NULL,
    raw_answers_json   jsonb         NOT NULL,
    score_details_json jsonb,
    survey_version     varchar(20)   NOT NULL,
    scoring_version    varchar(20)   NOT NULL,
    is_current         boolean       NOT NULL DEFAULT true,
    calculated_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_wellness_type_results PRIMARY KEY (result_id),
    CONSTRAINT fk_wtr_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_wtr_type CHECK (wellness_type IN ('FOREST','WATER','INNER','ACTIVITY')),
    CONSTRAINT ck_wtr_score CHECK (
        score_forest BETWEEN 0 AND 100 AND score_water BETWEEN 0 AND 100 AND
        score_inner BETWEEN 0 AND 100 AND score_activity BETWEEN 0 AND 100)
);
COMMENT ON TABLE wellness_type_results IS '의료적·심리학적 진단이 아님. 선행 연구의 동기 요인 구조를 참고해 재구성한 규칙 기반 선호 프로필';
COMMENT ON COLUMN wellness_type_results.score_details_json IS '유형별 원점수·정규화 과정. 채점 규칙 변경 시 과거 결과 재현용';

CREATE UNIQUE INDEX ux_wtr_user_current ON wellness_type_results (user_id) WHERE is_current;


-- 4-6. 일별 웰니스 상태 [C-2] ------------------------------------------------------------
CREATE TABLE daily_wellness (
    daily_id               char(26)      NOT NULL,
    user_id                char(26)      NOT NULL,
    record_date            date          NOT NULL,
    score_body_relaxation  smallint      NOT NULL,
    score_mental_calm      smallint      NOT NULL,
    score_vitality         smallint      NOT NULL,
    score_recovery_sense   smallint      NOT NULL,
    main_emotion           varchar(20),
    memo                   varchar(500),
    survey_version         varchar(20),
    created_at             timestamptz   NOT NULL DEFAULT now(),
    updated_at             timestamptz,
    CONSTRAINT pk_daily_wellness PRIMARY KEY (daily_id),
    CONSTRAINT fk_daily_wellness_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_daily_wellness UNIQUE (user_id, record_date),
    CONSTRAINT ck_daily_wellness_score CHECK (
        score_body_relaxation BETWEEN 0 AND 100 AND score_mental_calm BETWEEN 0 AND 100 AND
        score_vitality BETWEEN 0 AND 100 AND score_recovery_sense BETWEEN 0 AND 100)
);
COMMENT ON TABLE daily_wellness IS '홈 오늘의 컨디션 + 연속 기록(streak) 원천. record_date는 로컬 기준 날짜';

CREATE INDEX ix_daily_wellness_user_date ON daily_wellness (user_id, record_date DESC);


-- 4-7. 여행 [B-4] --------------------------------------------------------------------------
CREATE TABLE trips (
    trip_id                char(26)      NOT NULL,
    user_id                char(26)      NOT NULL,
    trip_title             varchar(100)  NOT NULL,
    template_id            char(26),
    region_name            varchar(50),
    cover_photo_local_key  varchar(100),
    main_emotion           varchar(20),
    start_date             date,
    end_date               date,
    status                 varchar(10)   NOT NULL DEFAULT 'DRAFT',
    type_at_trip           varchar(10),
    created_from           varchar(10)   NOT NULL DEFAULT 'MANUAL',
    created_at             timestamptz   NOT NULL DEFAULT now(),
    updated_at             timestamptz,
    CONSTRAINT pk_trips PRIMARY KEY (trip_id),
    CONSTRAINT fk_trips_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_trips_status CHECK (status IN ('DRAFT','PLANNED','ONGOING','COMPLETED','CANCELLED')),
    CONSTRAINT ck_trips_date CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_trips_created_from CHECK (created_from IN ('MANUAL','TEMPLATE','PROGRAM'))
);
COMMENT ON COLUMN trips.status IS 'DRAFT=임시저장, PLANNED=MY 내 일정 탭. REPORTED는 리포트 상태로 분리(report_generation_jobs)';
COMMENT ON COLUMN trips.created_from IS 'PROGRAM=시설 상세에서 자동 생성, MANUAL=MY에서 직접 생성';

CREATE INDEX ix_trips_user_status ON trips (user_id, status, start_date DESC);


-- 4-8. 일정 타임라인 [B-2] ----------------------------------------------------------------------
--  trip_courses + trip_places 통합. 화면의 혼합 타임라인과 구조가 일치한다.
CREATE TABLE trip_itinerary_items (
    itinerary_item_id   char(26)      NOT NULL,
    trip_id             char(26)      NOT NULL,
    user_id             char(26)      NOT NULL,
    item_type           varchar(15)   NOT NULL,
    day_no              integer       NOT NULL,
    start_time          time,
    end_time            time,
    display_order       integer       NOT NULL DEFAULT 0,
    title_snapshot      varchar(100)  NOT NULL,
    address_snapshot    varchar(200),
    facility_name_snapshot varchar(100),
    wellness_type_snapshot varchar(10),
    program_id          char(26),
    facility_id         char(26),
    external_content_id varchar(20),
    map_x               numeric(13,10),
    map_y               numeric(13,10),
    memo                varchar(500),
    created_at          timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_trip_itinerary_items PRIMARY KEY (itinerary_item_id),
    CONSTRAINT fk_tii_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_tii_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_tii_type CHECK (item_type IN
        ('PROGRAM','RESTAURANT','TOUR_SPOT','STAY','TRANSPORT','CUSTOM')),
    CONSTRAINT ck_tii_day CHECK (day_no >= 1),
    CONSTRAINT ck_tii_order CHECK (display_order >= 0)
);
COMMENT ON TABLE trip_itinerary_items IS '웰니스 코스와 주변 장소를 하나의 타임라인으로 관리. 측정은 item_type=PROGRAM에만 붙는다';
COMMENT ON COLUMN trip_itinerary_items.title_snapshot IS '원본 프로그램·장소 변경·삭제와 무관하게 표시 보장';

CREATE INDEX ix_tii_trip ON trip_itinerary_items (trip_id, day_no, start_time, display_order);
CREATE INDEX ix_tii_program ON trip_itinerary_items (program_id) WHERE program_id IS NOT NULL;


-- 4-9. 코스 전/후 상태 기록 [C-1, C-2] ------------------------------------------------------------
CREATE TABLE course_records (
    course_record_id       char(26)      NOT NULL,
    user_id                char(26)      NOT NULL,
    trip_id                char(26)      NOT NULL,
    itinerary_item_id      char(26)      NOT NULL,
    record_phase           varchar(6)    NOT NULL,
    score_body_relaxation  smallint,
    score_mental_calm      smallint,
    score_vitality         smallint,
    score_recovery_sense   smallint,
    photo_local_key        varchar(100),
    memo                   varchar(500),
    survey_version         varchar(20),
    recorded_at            timestamptz   NOT NULL DEFAULT now(),
    created_at             timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_course_records PRIMARY KEY (course_record_id),
    CONSTRAINT fk_course_records_items FOREIGN KEY (itinerary_item_id)
        REFERENCES trip_itinerary_items (itinerary_item_id) ON DELETE CASCADE,
    CONSTRAINT fk_course_records_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_course_records UNIQUE (itinerary_item_id, record_phase),
    CONSTRAINT ck_course_records_phase CHECK (record_phase IN ('BEFORE','AFTER')),
    CONSTRAINT ck_course_records_score CHECK (
        (score_body_relaxation IS NULL OR score_body_relaxation BETWEEN 0 AND 100) AND
        (score_mental_calm     IS NULL OR score_mental_calm     BETWEEN 0 AND 100) AND
        (score_vitality        IS NULL OR score_vitality        BETWEEN 0 AND 100) AND
        (score_recovery_sense  IS NULL OR score_recovery_sense  BETWEEN 0 AND 100))
);
COMMENT ON TABLE course_records IS '동일 4문항을 코스 전후 반복 측정. 근거 척도 POMS/STAI-State/SVS/REQ의 단일문항 변형';
COMMENT ON COLUMN course_records.photo_local_key IS '기기 발급 UUID. 사진 원본은 서버에 저장하지 않음';

CREATE INDEX ix_course_records_trip ON course_records (trip_id, recorded_at);
CREATE INDEX ix_course_records_user ON course_records (user_id, recorded_at DESC);


-- 4-10. 코스 기록 감정 태그 -------------------------------------------------------------------------
CREATE TABLE course_record_emotions (
    course_record_id  char(26)     NOT NULL,
    tag_code          varchar(20)  NOT NULL,
    created_at        timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_course_record_emotions PRIMARY KEY (course_record_id, tag_code),
    CONSTRAINT fk_cre_records FOREIGN KEY (course_record_id)
        REFERENCES course_records (course_record_id) ON DELETE CASCADE
);

CREATE INDEX ix_cre_tag ON course_record_emotions (tag_code);


-- 4-11. 여행 단위 전/후 상태 기록 [C-2] -----------------------------------------------------------------
CREATE TABLE trip_records (
    trip_record_id         char(26)      NOT NULL,
    user_id                char(26)      NOT NULL,
    trip_id                char(26)      NOT NULL,
    record_phase           varchar(6)    NOT NULL,
    score_body_relaxation  smallint,
    score_mental_calm      smallint,
    score_vitality         smallint,
    score_recovery_sense   smallint,
    photo_local_key        varchar(100),
    memo                   varchar(500),
    survey_version         varchar(20),
    recorded_at            timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_trip_records PRIMARY KEY (trip_record_id),
    CONSTRAINT fk_trip_records_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_trip_records_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_trip_records UNIQUE (trip_id, record_phase),
    CONSTRAINT ck_trip_records_phase CHECK (record_phase IN ('BEFORE','AFTER')),
    CONSTRAINT ck_trip_records_score CHECK (
        (score_body_relaxation IS NULL OR score_body_relaxation BETWEEN 0 AND 100) AND
        (score_mental_calm     IS NULL OR score_mental_calm     BETWEEN 0 AND 100) AND
        (score_vitality        IS NULL OR score_vitality        BETWEEN 0 AND 100) AND
        (score_recovery_sense  IS NULL OR score_recovery_sense  BETWEEN 0 AND 100))
);
COMMENT ON TABLE trip_records IS '여행 전체 단위 4축. 미응답 시 리포트는 코스 기록 평균으로 폴백';


-- 4-12. 여행 회복 경험 설문 응답 [C-1] -------------------------------------------------------------------
--  여행 전(기대 4문항) / 여행 후(몰입·교류·회상 9문항). 서로 문항이 달라 차이값을 계산하지 않는다.
CREATE TABLE trip_survey_responses (
    response_id          char(26)      NOT NULL,
    user_id              char(26)      NOT NULL,
    trip_id              char(26)      NOT NULL,
    survey_id            char(26)      NOT NULL,
    survey_phase         varchar(10)   NOT NULL,
    survey_version       varchar(20)   NOT NULL,
    scoring_version      varchar(20)   NOT NULL,
    anticipation_score   numeric(5,2),
    immersion_score      numeric(5,2),
    social_score         numeric(5,2),
    reminiscence_score   numeric(5,2),
    post_overall_score   numeric(5,2),
    full_profile_score   numeric(5,2),
    raw_answers_json     jsonb         NOT NULL,
    submitted_at         timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_trip_survey_responses PRIMARY KEY (response_id),
    CONSTRAINT fk_tsr_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_tsr_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_tsr_trip_phase UNIQUE (trip_id, survey_phase),
    CONSTRAINT ck_tsr_phase CHECK (survey_phase IN ('BEFORE','AFTER')),
    CONSTRAINT ck_tsr_score CHECK (
        (anticipation_score IS NULL OR anticipation_score BETWEEN 0 AND 100) AND
        (immersion_score    IS NULL OR immersion_score    BETWEEN 0 AND 100) AND
        (social_score       IS NULL OR social_score       BETWEEN 0 AND 100) AND
        (reminiscence_score IS NULL OR reminiscence_score BETWEEN 0 AND 100) AND
        (post_overall_score IS NULL OR post_overall_score BETWEEN 0 AND 100) AND
        (full_profile_score IS NULL OR full_profile_score BETWEEN 0 AND 100)),
    CONSTRAINT ck_tsr_phase_score CHECK (
        (survey_phase = 'BEFORE' AND anticipation_score IS NOT NULL
             AND immersion_score IS NULL AND social_score IS NULL AND reminiscence_score IS NULL)
     OR (survey_phase = 'AFTER'  AND anticipation_score IS NULL
             AND immersion_score IS NOT NULL AND social_score IS NOT NULL AND reminiscence_score IS NOT NULL))
);
COMMENT ON TABLE trip_survey_responses IS 'Xie et al.(2026) 4차원 구조를 참고하되 측정 시점을 전/후로 분리한 재구성 도구';
COMMENT ON COLUMN trip_survey_responses.full_profile_score IS '전후 설문이 모두 제출된 뒤 계산. 전후 차이값이 아니라 4차원 평균';


-- 4-13. 문항별 응답 [C-1] ------------------------------------------------------------------------------
CREATE TABLE trip_survey_answers (
    answer_id       char(26)      NOT NULL,
    response_id     char(26)      NOT NULL,
    user_id         char(26)      NOT NULL,
    trip_id         char(26)      NOT NULL,
    question_code   varchar(40)   NOT NULL,
    dimension_code  varchar(30)   NOT NULL,
    answer_value    smallint      NOT NULL,
    survey_version  varchar(20)   NOT NULL,
    answered_at     timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_trip_survey_answers PRIMARY KEY (answer_id),
    CONSTRAINT fk_tsa_responses FOREIGN KEY (response_id)
        REFERENCES trip_survey_responses (response_id) ON DELETE CASCADE,
    CONSTRAINT fk_tsa_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_tsa_question UNIQUE (response_id, question_code),
    CONSTRAINT ck_tsa_value CHECK (answer_value BETWEEN 1 AND 7)
);
COMMENT ON TABLE trip_survey_answers IS 'raw_answers_json과 병행 저장. JSON은 원본 보존, 행은 통계·관리자 조회';

CREATE INDEX ix_tsa_dimension ON trip_survey_answers (dimension_code, answer_value);


-- 4-14. 셋로그 ------------------------------------------------------------------------------------------
CREATE TABLE setlogs (
    setlog_id              char(26)      NOT NULL,
    user_id                char(26)      NOT NULL,
    trip_id                char(26),
    itinerary_item_id      char(26),
    log_date               date          NOT NULL,
    title                  varchar(100),
    location_name          varchar(100),
    main_emotion           varchar(20),
    score_body_relaxation  smallint,
    score_mental_calm      smallint,
    score_vitality         smallint,
    score_recovery_sense   smallint,
    photo_local_key        varchar(100),
    memo                   varchar(500),
    created_at             timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_setlogs PRIMARY KEY (setlog_id),
    CONSTRAINT fk_setlogs_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT fk_setlogs_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT ck_setlogs_score CHECK (
        (score_body_relaxation IS NULL OR score_body_relaxation BETWEEN 0 AND 100) AND
        (score_mental_calm     IS NULL OR score_mental_calm     BETWEEN 0 AND 100) AND
        (score_vitality        IS NULL OR score_vitality        BETWEEN 0 AND 100) AND
        (score_recovery_sense  IS NULL OR score_recovery_sense  BETWEEN 0 AND 100))
);

CREATE INDEX ix_setlogs_user_date ON setlogs (user_id, log_date DESC);


CREATE TABLE setlog_emotions (
    setlog_id   char(26)     NOT NULL,
    tag_code    varchar(20)  NOT NULL,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT pk_setlog_emotions PRIMARY KEY (setlog_id, tag_code),
    CONSTRAINT fk_se_setlogs FOREIGN KEY (setlog_id) REFERENCES setlogs (setlog_id) ON DELETE CASCADE
);

CREATE INDEX ix_se_tag ON setlog_emotions (tag_code);


-- 4-15. 기기 로컬 자산 등록 [E-5] ----------------------------------------------------------------------------
CREATE TABLE record_local_assets (
    local_asset_id  char(26)      NOT NULL,
    user_id         char(26)      NOT NULL,
    device_id       varchar(100)  NOT NULL,
    domain_type     varchar(20)   NOT NULL,
    domain_id       char(26)      NOT NULL,
    asset_type      varchar(10)   NOT NULL DEFAULT 'PHOTO',
    local_key       varchar(100)  NOT NULL,
    status          varchar(10)   NOT NULL DEFAULT 'ACTIVE',
    registered_at   timestamptz   NOT NULL DEFAULT now(),
    deleted_at      timestamptz,
    CONSTRAINT pk_record_local_assets PRIMARY KEY (local_asset_id),
    CONSTRAINT fk_rla_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_rla_key UNIQUE (user_id, local_key),
    CONSTRAINT ck_rla_domain CHECK (domain_type IN ('COURSE_RECORD','TRIP_RECORD','SETLOG','TRIP_COVER')),
    CONSTRAINT ck_rla_status CHECK (status IN ('ACTIVE','MISSING','DELETED'))
);
COMMENT ON TABLE record_local_assets IS '사진 원본은 저장하지 않음. 다른 기기 접근 시 깨진 이미지 대신 안내를 표시하기 위한 등록부';

CREATE INDEX ix_rla_domain ON record_local_assets (domain_type, domain_id) WHERE status = 'ACTIVE';


-- 4-16. 찜한 항목 -------------------------------------------------------------------------------------------
CREATE TABLE bookmarks (
    bookmark_id         char(26)      NOT NULL,
    user_id             char(26)      NOT NULL,
    target_type         varchar(10)   NOT NULL,
    target_id           char(26)      NOT NULL,
    title_snapshot      varchar(100)  NOT NULL,
    image_url_snapshot  varchar(500),
    region_name         varchar(50),
    created_at          timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_bookmarks PRIMARY KEY (bookmark_id),
    CONSTRAINT fk_bookmarks_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_bookmarks UNIQUE (user_id, target_type, target_id),
    CONSTRAINT ck_bookmarks_type CHECK (target_type IN ('PROGRAM','FACILITY'))
);


-- 4-17. 리포트 생성 작업 [B-3] --------------------------------------------------------------------------------
CREATE TABLE report_generation_jobs (
    job_id          char(26)      NOT NULL,
    trip_id         char(26)      NOT NULL,
    user_id         char(26)      NOT NULL,
    status          varchar(15)   NOT NULL DEFAULT 'PENDING',
    input_hash      varchar(64)   NOT NULL,
    prompt_version  varchar(20),
    model_name      varchar(50),
    provider        varchar(30),
    attempt_count   integer       NOT NULL DEFAULT 0,
    next_retry_at   timestamptz,
    locked_at       timestamptz,
    locked_by       varchar(50),
    requested_at    timestamptz   NOT NULL DEFAULT now(),
    started_at      timestamptz,
    completed_at    timestamptz,
    error_code      varchar(30),
    error_message   varchar(500),
    CONSTRAINT pk_report_generation_jobs PRIMARY KEY (job_id),
    CONSTRAINT fk_rgj_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_rgj_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ck_rgj_status CHECK (status IN
        ('PENDING','GENERATING','SUCCEEDED','PARTIAL','FALLBACK','FAILED'))
);
COMMENT ON TABLE report_generation_jobs IS 'LLM 호출은 지연·실패가 정상 범주. HTTP 요청 안에서 대기시키지 않는다';
COMMENT ON COLUMN report_generation_jobs.input_hash IS '동일 입력 재요청 시 중복 생성 방지(멱등)';

CREATE UNIQUE INDEX ux_rgj_active ON report_generation_jobs (trip_id)
    WHERE status IN ('PENDING','GENERATING');
CREATE INDEX ix_rgj_dispatch ON report_generation_jobs (next_retry_at)
    WHERE status = 'PENDING';


-- 4-18. 회복 리포트 -----------------------------------------------------------------------------------------------
CREATE TABLE trip_reports (
    report_id                char(26)      NOT NULL,
    trip_id                  char(26)      NOT NULL,
    user_id                  char(26)      NOT NULL,
    job_id                   char(26),
    computed_json            jsonb         NOT NULL,
    report_json              jsonb         NOT NULL,
    summary_text             text,
    story_text               text,
    recommended_activity     varchar(300),
    cover_image_local_key    varchar(100),
    prompt_version           varchar(20),
    model_name               varchar(50),
    created_at               timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_trip_reports PRIMARY KEY (report_id),
    CONSTRAINT fk_trip_reports_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_trip_reports_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_trip_reports UNIQUE (trip_id)
);
COMMENT ON TABLE trip_reports IS '숫자 계산은 서버(computed_json), AI는 문장화만(report_json). 사진은 외부 전송하지 않음';


-- 4-19. 코스별 리포트 상세 -------------------------------------------------------------------------------------------
CREATE TABLE report_details (
    detail_id                char(26)      NOT NULL,
    report_id                char(26)      NOT NULL,
    itinerary_item_id        char(26)      NOT NULL,
    display_order            integer       NOT NULL DEFAULT 0,
    body_relaxation_before   smallint,
    body_relaxation_after    smallint,
    mental_calm_before       smallint,
    mental_calm_after        smallint,
    vitality_before          smallint,
    vitality_after           smallint,
    recovery_sense_before    smallint,
    recovery_sense_after     smallint,
    comparison_status        varchar(12)   NOT NULL DEFAULT 'COMPLETE',
    summary_text             varchar(500),
    created_at               timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_report_details PRIMARY KEY (detail_id),
    CONSTRAINT fk_report_details_reports FOREIGN KEY (report_id)
        REFERENCES trip_reports (report_id) ON DELETE CASCADE,
    CONSTRAINT ck_report_details_order CHECK (display_order >= 0),
    CONSTRAINT ck_report_details_status CHECK (comparison_status IN ('COMPLETE','INCOMPLETE'))
);
COMMENT ON COLUMN report_details.comparison_status IS 'BEFORE/AFTER 중 하나가 없으면 INCOMPLETE. 화면에 비교 기록 부족으로 표시';

CREATE INDEX ix_report_details_report ON report_details (report_id, display_order);


-- 4-20. 공개 회복 기록 [F-1] -----------------------------------------------------------------------------------------
--  노출 항목 = 유형 스냅샷 · 4축 변화량 · 후기 텍스트 · 방문 월
--  사진 · 실명 · 일 단위 날짜 · user_id 는 응답에 포함하지 않는다.
CREATE TABLE shared_records (
    share_id                 char(26)      NOT NULL,
    user_id                  char(26)      NOT NULL,
    trip_id                  char(26)      NOT NULL,
    facility_id              char(26),
    wellness_type_snapshot   varchar(10)   NOT NULL,
    delta_body_relaxation    smallint,
    delta_mental_calm        smallint,
    delta_vitality           smallint,
    delta_recovery_sense     smallint,
    review_text              varchar(500),
    visited_ym               char(7),
    status                   varchar(20)   NOT NULL DEFAULT 'PUBLIC',
    pii_check_status         varchar(10)   NOT NULL DEFAULT 'PENDING',
    report_count             integer       NOT NULL DEFAULT 0,
    created_at               timestamptz   NOT NULL DEFAULT now(),
    updated_at               timestamptz,
    CONSTRAINT pk_shared_records PRIMARY KEY (share_id),
    CONSTRAINT fk_shared_records_trips FOREIGN KEY (trip_id) REFERENCES trips (trip_id) ON DELETE CASCADE,
    CONSTRAINT fk_shared_records_users FOREIGN KEY (user_id) REFERENCES users (user_id),
    CONSTRAINT ux_shared_records UNIQUE (trip_id),
    CONSTRAINT ck_shared_records_status CHECK (status IN
        ('PUBLIC','HIDDEN_BY_USER','HIDDEN_BY_CONSENT','HIDDEN_BY_ADMIN')),
    CONSTRAINT ck_shared_records_pii CHECK (pii_check_status IN ('PENDING','PASSED','FLAGGED')),
    CONSTRAINT ck_shared_records_type CHECK (
        wellness_type_snapshot IN ('FOREST','WATER','INNER','ACTIVITY'))
);
COMMENT ON COLUMN shared_records.status IS 'HIDDEN_BY_CONSENT는 동의 철회로 숨긴 상태. 재동의해도 자동 복구하지 않고 사용자가 다시 선택';
COMMENT ON COLUMN shared_records.visited_ym IS 'YYYY-MM. 일 단위 미노출로 재식별 위험 감소';

CREATE INDEX ix_shared_public ON shared_records (created_at DESC) WHERE status = 'PUBLIC';
CREATE INDEX ix_shared_facility ON shared_records (facility_id, created_at DESC) WHERE status = 'PUBLIC';
CREATE INDEX ix_shared_type ON shared_records (wellness_type_snapshot, created_at DESC) WHERE status = 'PUBLIC';


-- 4-21. 공개 기록 신고 [F-1] --------------------------------------------------------------------------------------------
CREATE TABLE shared_record_reports (
    report_id       char(26)      NOT NULL,
    share_id        char(26)      NOT NULL,
    reporter_id     char(26)      NOT NULL,
    reason_code     varchar(20)   NOT NULL,
    reason_text     varchar(300),
    status          varchar(10)   NOT NULL DEFAULT 'PENDING',
    handled_at      timestamptz,
    handled_by      varchar(50),
    created_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_shared_record_reports PRIMARY KEY (report_id),
    CONSTRAINT fk_srr_shares FOREIGN KEY (share_id)
        REFERENCES shared_records (share_id) ON DELETE CASCADE,
    CONSTRAINT fk_srr_users FOREIGN KEY (reporter_id) REFERENCES users (user_id),
    CONSTRAINT ux_srr UNIQUE (share_id, reporter_id),
    CONSTRAINT ck_srr_reason CHECK (reason_code IN
        ('PERSONAL_INFO','ABUSE','SPAM','FALSE_INFO','OTHER')),
    CONSTRAINT ck_srr_status CHECK (status IN ('PENDING','ACCEPTED','REJECTED'))
);


-- 4-22. 탈퇴 파기 작업 [D-3] -----------------------------------------------------------------------------------------------
CREATE TABLE account_deletion_jobs (
    deletion_job_id  char(26)      NOT NULL,
    user_id          char(26)      NOT NULL,
    email_hash       varchar(64)   NOT NULL,
    status           varchar(20)   NOT NULL DEFAULT 'PENDING',
    scheduled_at     timestamptz   NOT NULL,
    db_purged_at     timestamptz,
    storage_purged_at timestamptz,
    cache_purged_at  timestamptz,
    completed_at     timestamptz,
    attempt_count    integer       NOT NULL DEFAULT 0,
    error_code       varchar(30),
    created_at       timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT pk_account_deletion_jobs PRIMARY KEY (deletion_job_id),
    CONSTRAINT ux_adj_user UNIQUE (user_id),
    CONSTRAINT ck_adj_status CHECK (status IN
        ('PENDING','DB_PURGED','STORAGE_PURGED','CACHE_PURGED','COMPLETED','FAILED'))
);
COMMENT ON TABLE account_deletion_jobs IS 'users에 CASCADE를 걸지 않으므로 파기는 이 작업이 단계별로 수행. user_id는 FK를 걸지 않는다(사용자 삭제 후에도 감사 기록 유지)';

CREATE INDEX ix_adj_dispatch ON account_deletion_jobs (scheduled_at)
    WHERE status <> 'COMPLETED';


-- =====================================================================
--  5. 초기 데이터
-- =====================================================================

INSERT INTO emotion_tags (tag_code, tag_name, valence, arousal, icon, display_order) VALUES
    ('CALM',      '평온',    'POSITIVE', 'LOW',  'leaf',     1),
    ('RELAXED',   '이완',    'POSITIVE', 'LOW',  'water',    2),
    ('LIGHT',     '가벼움',  'POSITIVE', 'LOW',  'feather',  3),
    ('REFRESHED', '충전',    'POSITIVE', 'HIGH', 'sun',      4),
    ('EXCITED',   '설렘',    'POSITIVE', 'HIGH', 'sparkle',  5),
    ('LIVELY',    '활기',    'POSITIVE', 'HIGH', 'bolt',     6),
    ('TIRED',     '피곤함',  'NEGATIVE', 'LOW',  'moon',     7),
    ('HEAVY',     '무거움',  'NEGATIVE', 'LOW',  'cloud',    8),
    ('GLOOMY',    '가라앉음','NEGATIVE', 'LOW',  'rain',     9),
    ('STUFFY',    '답답함',  'NEGATIVE', 'HIGH', 'fog',     10),
    ('ANXIOUS',   '불안',    'NEGATIVE', 'HIGH', 'wave',    11),
    ('IRRITATED', '예민함',  'NEGATIVE', 'HIGH', 'spark',   12);

INSERT INTO effect_categories (effect_code, effect_name, description, display_order) VALUES
    ('BODY_RECOVERY',  '신체 회복',   '피로 해소, 근육 이완',        1),
    ('MENTAL_CALM',    '마음 안정',   '스트레스 완화, 정서적 안정',   2),
    ('RELAXATION',     '깊은 이완',   '긴장 해소, 편안함',           3),
    ('BALANCE',        '균형',        '몸과 마음의 균형 회복',        4),
    ('VITALITY',       '활력 충전',   '에너지 회복, 기운 상승',       5),
    ('REFRESH',        '리프레시',    '기분 전환, 재충전',           6),
    ('SLEEP_QUALITY',  '수면 개선',   '숙면 도움',                   7);


-- =====================================================================
--  운영 참고
--
--  · 시설 동기화 UPSERT — 큐레이션 컬럼은 SET 대상에서 제외한다
--      INSERT INTO facilities (...) VALUES (...)
--      ON CONFLICT (content_id) DO UPDATE SET
--          facility_name = EXCLUDED.facility_name, ..., last_seen_at = now();
--      -- wellness_type, is_type_confirmed, is_gov_certified, is_curated, tags 제외
--
--  · 프로그램 파싱 — DELETE 후 재삽입하지 않는다 (program_id 유지)
--      ON CONFLICT (source_key) DO UPDATE SET ..., last_seen_at = now();
--      이번 배치에서 발견되지 않은 건은 is_active = false 로만 처리
--
--  · 알림 발송 — 멀티 인스턴스 대응
--      SELECT ... FROM notifications
--       WHERE status = 'PENDING' AND scheduled_at <= now()
--       ORDER BY scheduled_at FOR UPDATE SKIP LOCKED LIMIT 100;
--
--  · 피드 조회 — 동의 유효성 확인 필수
--      SELECT sr.* FROM shared_records sr
--        JOIN user_consents uc ON uc.user_id = sr.user_id
--         AND uc.consent_type = 'SHARE' AND uc.is_agreed AND uc.withdrawn_at IS NULL
--       WHERE sr.status = 'PUBLIC' AND sr.pii_check_status = 'PASSED';
--
--  · 탈퇴 파기 — users 에 CASCADE 가 없으므로 순서대로 삭제한다
--      자식 테이블 → trips 하위 → users 순. account_deletion_jobs 가 단계 기록
-- =====================================================================
