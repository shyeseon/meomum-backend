-- ShedLock이 스케줄 잠금 상태를 저장하는 테이블. 스키마는 ShedLock 공식 문서 권장 형태 그대로.
-- 인스턴스가 여러 대 떠도 이 테이블의 행 잠금으로 같은 @SchedulerLock 이름의 스케줄이 동시에 두 번 실행되지 않는다.
CREATE TABLE shedlock (
    name       VARCHAR(64) NOT NULL,
    lock_until TIMESTAMP   NOT NULL,
    locked_at  TIMESTAMP   NOT NULL,
    locked_by  VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
);
