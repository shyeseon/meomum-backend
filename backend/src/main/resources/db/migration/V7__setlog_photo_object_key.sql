-- 일정 후기(셋로그) 사진을 기기 로컬 저장에서 오브젝트 스토리지(S3) 업로드로 전환한다
-- (AGENTS.md 절대규칙 2번 예외 대상에 일정 후기 사진을 추가하는 정책 변경 — 2026-08-31).
-- photo_local_key는 과거 방식으로 저장된 기존 레코드를 위해 남겨두고, 새로 저장되는 사진은
-- photo_object_key(S3 오브젝트 키)를 사용한다.
ALTER TABLE setlogs ADD COLUMN photo_object_key varchar(255);
COMMENT ON COLUMN setlogs.photo_object_key IS '일정 후기 사진의 S3 오브젝트 키. photo_local_key는 과거 기기 로컬 저장 방식의 흔적으로만 남아있다.';
