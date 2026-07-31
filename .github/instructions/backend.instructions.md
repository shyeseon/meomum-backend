---
applyTo: "backend/**"
---

# 백엔드 코드 지침

저장소 전역 규칙은 `.github/copilot-instructions.md`에 있다.
이 파일은 `backend/` 하위 코드에만 적용된다.

## 패키지 구조

도메인별로 나눈다.

```
com.mumeom.{common|account|wellness|catalog|trip|record|survey|report|feed|notify|batch}
  └── controller / service / mapper / domain / dto
```

다른 도메인의 Mapper를 직접 호출하지 않는다. Service 인터페이스를 통한다.

## 레이어 책임

- **Controller** — DTO 변환·검증만. 비즈니스 로직·트랜잭션 없음
- **Service** — 흐름과 트랜잭션 경계. SQL·계산 로직 없음
- **Domain** — 계산·규칙·상태 전이. DB 접근 없음
- **Mapper** — SQL만

계산은 도메인 객체에 둔다. Spring 컨텍스트 없이 테스트할 수 있어야 한다.

```java
// 좋음
var delta = CourseRecordPair.of(before, after).delta();

// 나쁨
int d = after.getScoreMentalCalm() - before.getScoreMentalCalm();
```

## MyBatis

- 인터페이스 + XML (`resources/mapper/{domain}/`)
- `SELECT *` 금지 — 컬럼 명시
- `#{param}` 사용, `${param}` 금지
- ORDER BY 동적 처리는 허용 목록 검증 후에만
- 동적 쿼리는 `<where>`, `<if>` 사용
- 사용자 조회에 항상 `deleted_at IS NULL`
- 파라미터 2개 이상이면 `@Param` 명시

## 트랜잭션

```java
@Transactional(readOnly = true)   // 조회
@Transactional                    // 변경
```

Controller에 붙이지 않는다.

**외부 API 호출을 트랜잭션 안에 두지 않는다.** LLM 호출은 60초가 걸릴 수 있어 커넥션을 붙잡는다. 짧은 트랜잭션 두 번으로 나눈다.

## 예외

```
BusinessException       422
NotFoundException       404
ForbiddenException      403
ConflictException       409
InvalidRequestException 400
```

`@RestControllerAdvice`에서 공통 봉투로 변환한다.

```json
{ "success": false, "data": null,
  "error": { "code": "TRIP_NOT_FOUND", "message": "여행을 찾을 수 없습니다" } }
```

로그에 개인정보를 쓰지 않는다. 응답에 스택트레이스·SQL을 노출하지 않는다.

## DTO

`record`를 쓴다. Bean Validation을 DTO에 붙이고 Service에서 다시 검증하지 않는다.

```java
public record CourseRecordCreateRequest(
    @NotNull RecordPhase phase,
    @Min(0) @Max(100) Integer scoreBodyRelaxation,
    @Min(0) @Max(100) Integer scoreMentalCalm,
    @Min(0) @Max(100) Integer scoreVitality,
    @Min(0) @Max(100) Integer scoreRecoverySense,
    List<String> emotionTags,
    @Size(max = 100) String photoLocalKey,
    @Size(max = 50) String deviceId,
    @Size(max = 500) String memo
) {}
```

## ID · 날짜

```java
String id = Ulid.next();                     // char(26)
OffsetDateTime.now(ZoneOffset.UTC)           // created_at, recorded_at
LocalDate.now(ZoneId.of("Asia/Seoul"))       // record_date, log_date, start_date
```

체감 날짜에 UTC를 쓰면 자정 근처 기록이 하루 밀린다.

## 배치

- `@Scheduled`는 `batch` 패키지에만
- `@SchedulerLock`(ShedLock)으로 멀티 인스턴스 중복 실행 차단
- 큐 소비는 `FOR UPDATE SKIP LOCKED`
- 시설 UPSERT 시 큐레이션 컬럼 제외
  (`wellness_type`, `is_type_confirmed`, `is_gov_certified`, `is_curated`, `tags`)
- 프로그램 재파싱은 `source_key` 기준 UPSERT. DELETE 후 INSERT 금지
  (`program_id`가 바뀌면 북마크·일정 참조가 끊어진다)

## 리포트 생성

동기 API에서 LLM을 호출하지 않는다.

```
POST /trips/{id}/reports  → 202 Accepted (jobId)
워커가 FOR UPDATE SKIP LOCKED로 폴링 → 생성
GET  /trips/{id}/reports  → 상태 + 결과
```

3회 실패 시 `FALLBACK` 템플릿을 생성한다. 사용자에게 빈 화면을 주지 않는다.

## 권한

모든 사용자 리소스 접근에 소유권을 확인한다.

```java
if (!trip.userId().equals(currentUserId)) throw new ForbiddenException();
```

## 테스트

- 계산 로직은 단위 테스트 필수 (Spring 없이)
- Mapper·통합 테스트는 Testcontainers PostgreSQL 18. **H2 금지**
  (부분 인덱스·jsonb·timestamptz가 다르게 동작)
- 테스트 이름은 한국어로 검증 내용을 쓴다
- `@MockBean`·`@SpyBean`은 Spring Boot 4.0에서 제거됐다
