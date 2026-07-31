# 아키텍처

---

## 1. 전체 구성

```
┌─────────────┐
│  Mobile App │  사진 로컬 저장 · 상태 기록
└──────┬──────┘
       │ REST (JWT)
┌──────▼──────────────────────────────────┐
│  Spring Boot 4.1                        │
│                                         │
│  ┌─────────┐  ┌─────────┐  ┌─────────┐  │
│  │   API   │  │  Batch  │  │ Worker  │  │
│  └────┬────┘  └────┬────┘  └────┬────┘  │
│       └────────────┼────────────┘       │
│              ┌─────▼─────┐              │
│              │  Service  │              │
│              └─────┬─────┘              │
│              ┌─────▼─────┐              │
│              │  Mapper   │  MyBatis     │
│              └─────┬─────┘              │
└────────────────────┼────────────────────┘
                     │
       ┌─────────────┼─────────────┐
  ┌────▼────┐  ┌─────▼─────┐  ┌────▼────┐
  │PostgreSQL│  │  TourAPI  │  │   LLM   │
  │    18    │  │ (외부수집) │  │ (리포트) │
  └──────────┘  └───────────┘  └─────────┘
```

---

## 2. 레이어

```
Controller  요청/응답 변환, 검증. 비즈니스 로직 없음
Service     비즈니스 로직, 트랜잭션 경계
Mapper      SQL. MyBatis 인터페이스 + XML
Domain      도메인 객체, 값 객체, 계산 로직
```

**계산 로직은 Domain에 둔다.** 점수 환산·변화량 계산은 Service가 아니라 도메인 객체의 책임이다. 테스트가 쉬워지고 규칙이 한곳에 모인다.

```java
// 좋음 — 도메인이 계산
CourseRecordPair pair = CourseRecordPair.of(before, after);
AxisDelta delta = pair.delta();          // 도메인 계산

// 나쁨 — 서비스가 계산
int d = after.getScoreMentalCalm() - before.getScoreMentalCalm();
```

---

## 3. 패키지 구조

도메인별로 나눈다. 레이어별로 나누지 않는다.

```
com.mumeom
├── common
│   ├── config          Spring 설정
│   ├── exception       공통 예외, 핸들러
│   ├── response        ApiResponse, ErrorCode
│   ├── security        JWT, 인증 필터
│   └── util            ULID, 해시
│
├── account
│   ├── controller
│   ├── service
│   ├── mapper
│   ├── domain
│   └── dto
│
├── wellness            유형 체크 · 일별 컨디션
├── catalog             시설 · 프로그램 · 테마
├── trip                여행 · 일정 타임라인 · 북마크
├── record              코스/여행 기록 · 셋로그
├── survey              설문 정의 · 회복 경험 설문
├── report              리포트 작업 · 리포트
├── feed                공개 기록 · 신고
├── notify              알림
└── batch
    ├── tourapi         수집
    ├── parser          expguide 파싱
    ├── scheduler       알림 스케줄러
    └── worker          리포트 생성 워커
```

**도메인 간 참조 규칙**

```
같은 도메인 내부      자유
다른 도메인           Service 인터페이스를 통해서만
                     다른 도메인의 Mapper를 직접 호출하지 않는다
common                모든 도메인이 참조 가능
batch                 여러 도메인의 Service 참조 가능
```

---

## 4. 비동기 처리

### 4.1 리포트 생성

동기 API에서 LLM을 호출하지 않는다.

```
① POST /trips/{id}/reports
   → report_generation_jobs INSERT (status=PENDING)
   → 202 Accepted { jobId }

② 워커 (스케줄러, 5초 간격)
   → SELECT ... WHERE status='PENDING' FOR UPDATE SKIP LOCKED
   → status=GENERATING, locked_by=인스턴스ID
   → computed_json 계산 (서버)
   → LLM 호출
   → 숫자 검증
   → SUCCEEDED / PARTIAL / FALLBACK / FAILED

③ GET /trips/{id}/reports
   → 상태 + (완료 시) 결과
```

**중복 실행 방지**

```sql
CREATE UNIQUE INDEX ux_rgj_active ON report_generation_jobs (trip_id)
    WHERE status IN ('PENDING','GENERATING');
```

**재시도** — 지수 백오프. 3회 실패 시 `FALLBACK`으로 규칙 기반 템플릿을 생성한다. 사용자에게 빈 화면을 주지 않는다.

### 4.2 알림 발송

같은 패턴을 쓴다.

```sql
SELECT * FROM notifications
 WHERE status = 'PENDING' AND scheduled_at <= now()
 ORDER BY scheduled_at
 FOR UPDATE SKIP LOCKED
 LIMIT 100;
```

배치 잡 전체 단위 잠금은 ShedLock을 적용한다.

---

## 5. 외부 연동

### 5.1 TourAPI

| 항목 | 내용 |
|---|---|
| 호출 시점 | 배치 (수집) + 실시간 (주변 장소 검색) |
| 실패 처리 | 재시도 3회 → `api_sync_log`에 기록 |
| 타임아웃 | connect 3s / read 10s |
| 원문 보존 | `exp_guide_raw`, `api_mdfcn_raw`에 저장 |

**원문을 보존하는 이유** — 파싱 로직을 바꿨을 때 API를 다시 호출하지 않고 재파싱할 수 있다.

### 5.2 LLM

| 항목 | 내용 |
|---|---|
| 호출 위치 | 워커에서만. Controller·Service 직접 호출 금지 |
| 전송 데이터 | `computed_json` (수치·텍스트만) |
| 전송 금지 | 사진, 이메일, 닉네임, 정확한 날짜 |
| 타임아웃 | 60s |
| 키 관리 | 서버 환경변수. 클라이언트 노출 금지 |

**응답 검증** — LLM이 만들어낸 숫자가 `computed_json`에 없으면 폴백한다.

```java
if (!numbersIn(response).allMatch(computed::contains)) {
    return fallbackTemplate(computed);
}
```

---

## 6. 트랜잭션 경계

```
Service 메서드 = 트랜잭션 단위
Controller에 @Transactional 금지
외부 API 호출을 트랜잭션 안에 두지 않는다
```

**외부 호출과 DB 쓰기를 분리한다.**

```java
// 나쁨 — 외부 호출이 트랜잭션을 붙잡고 있음
@Transactional
public void generate(String tripId) {
    var computed = calculate(tripId);
    var result = llmClient.call(computed);   // 60초 걸릴 수 있음
    reportMapper.insert(result);
}

// 좋음
public void generate(String tripId) {
    var computed = txService.calculateAndMark(tripId);  // 짧은 트랜잭션
    var result = llmClient.call(computed);              // 트랜잭션 밖
    txService.saveResult(tripId, result);               // 짧은 트랜잭션
}
```

---

## 7. 설정 프로파일

```
local   로컬 개발. Testcontainers 또는 Docker PostgreSQL
dev     개발 서버
prod    운영
```

| 항목 | local | prod |
|---|---|---|
| Flyway | `baseline-on-migrate: true` | 명시적 마이그레이션만 |
| SQL 로그 | 전체 출력 | 느린 쿼리만 |
| LLM | 목 응답 옵션 제공 | 실제 호출 |
| 배치 | 수동 트리거 | 스케줄 실행 |

---

## 8. 확장 시 고려사항

| 시점 | 조치 |
|---|---|
| 시설 1,000건 초과 | 좌표 검색에 PostGIS 도입 검토 (현재는 단순 계산으로 충분) |
| 리포트 생성량 증가 | 워커를 별도 프로세스로 분리 |
| 피드 트래픽 증가 | 조회 캐시 + 커서 페이징 |
| 알림 발송량 증가 | 외부 큐(SQS 등)로 이관 |

현재 규모(시설 174건)에서는 위 조치가 모두 과잉이다. **미리 만들지 않는다.**
