-- TourAPI 웰니스 유형 LLM 분류 배치(CLASSIFY_WELLNESS_TYPE)와, TOUR_API_KEY 미설정 시 배치를
-- 건너뛴 상태(SKIPPED)를 기록할 수 있도록 api_sync_log의 컬럼 길이·CHECK 제약을 넓힌다.
-- 'CLASSIFY_WELLNESS_TYPE'(22자)이 기존 varchar(20)을 넘어서 컬럼 자체도 늘려야 한다.
ALTER TABLE api_sync_log ALTER COLUMN sync_kind TYPE varchar(30);

ALTER TABLE api_sync_log DROP CONSTRAINT ck_api_sync_log_kind;
ALTER TABLE api_sync_log ADD CONSTRAINT ck_api_sync_log_kind
    CHECK (sync_kind IN ('LIST', 'DETAIL_INTRO', 'DETAIL_COMMON', 'PARSE_PROGRAM', 'CLASSIFY_WELLNESS_TYPE'));

ALTER TABLE api_sync_log DROP CONSTRAINT ck_api_sync_log_status;
ALTER TABLE api_sync_log ADD CONSTRAINT ck_api_sync_log_status
    CHECK (status IN ('SUCCESS', 'PARTIAL', 'FAILED', 'SKIPPED'));
