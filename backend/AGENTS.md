# backend/AGENTS.md

백엔드 코드 작성 시 적용되는 세부 지침이다.
공통 규칙은 루트 `AGENTS.md`, 상세 규칙은 `docs/`에 있다.

---

## 1. 패키지 구조

도메인별로 나눈다. 레이어별로 나누지 않는다.

```
com.mumeom
├── common      config · exception · response · security · util
├── account     사용자 · 인증 · 동의 · 탈퇴
├── wellness    유형 체크 · 일별 컨디션
├── catalog     시설 · 프로그램 · 테마
├── trip        여행 · 일정 타임라인 · 북마크
├── record      코스/여행 기록 · 셋로그
├── survey      설문 정의 · 회복 경험 설문
├── report      리포트 작업 · 리포트
├── feed        공개 기록 · 신고
├── notify      알림
└── batch       tourapi · parser · scheduler · worker
```

각 도메인 내부는 `controller / service / mapper / domain / dto`.

**도메인 간 참조**

```
허용   다른 도메인의 Service 인터페이스
금지   다른 도메인의 Mapper 직접 호출
금지   다른 도메인의 domain 객체를 DTO로 그대로 노출
```

---

## 2. 레이어 책임

| 레이어 | 하는 일 | 하지 않는 일 |
|---|---|---|
| Controller | 요청/응답 변환, DTO 검증 | 비즈니스 로직, 트랜잭션 |
| Service | 비즈니스 흐름, 트랜잭션 경계 | SQL, 계산 로직 |
| Domain | 계산, 규칙, 상태 전이 | DB 접근 |
| Mapper | SQL | 로직 |

**계산은 도메인에 둔다.**

```java
// 좋음
var delta = CourseRecordPair.of(before, after).delta();

// 나쁨 — 서비스가 계산
int d = after.getScoreMentalCalm() - before.getScoreMentalCalm();
```

이유는 두 가지다. Spring 없이 테스트할 수 있고, 규칙이 한곳에 모인다.

---

## 3. MyBatis

### 인터페이스 + XML

```
mapper/TripMapper.java                        인터페이스
resources/mapper/trip/TripMapper.xml          SQL
```

애노테이션 SQL(`@Select`)은 3줄 이하 단순 쿼리에만 쓴다. 그 이상은 XML로 뺀다.

### 규칙

```
□ SELECT * 금지 — 컬럼 명시
□ 동적 쿼리는 <where>, <if> 사용. 문자열 조립 금지
□ resultMap을 정의하고 재사용
□ 파라미터 2개 이상이면 @Param 명시
□ 사용자 조회에는 항상 deleted_at IS NULL
```

```xml
<select id="findActiveByEmail" resultMap="userMap">
    SELECT user_id, email, nickname, created_at
      FROM users
     WHERE lower(email) = lower(#{email})
       AND deleted_at IS NULL
</select>
```

### SQL 인젝션

```
사용   #{param}     PreparedStatement 바인딩
금지   ${param}     문자열 치환
예외   ORDER BY 컬럼명 — 허용 목록 검증 후에만
```

```java
// ORDER BY 처리
private static final Set<String> ALLOWED_SORT =
    Set.of("recommended", "latest", "delta");

if (!ALLOWED_SORT.contains(sort)) throw new InvalidRequestException();
```

---

## 4. 트랜잭션

```
@Transactional은 Service에만
Controller에 붙이지 않는다
readOnly = true 를 조회에 명시
```

**외부 API 호출을 트랜잭션 안에 두지 않는다.**

```java
// 나쁨 — LLM 호출이 60초간 커넥션을 붙잡는다
@Transactional
public void generate(String tripId) {
    var computed = calculate(tripId);
    var result = llmClient.call(computed);
    reportMapper.insert(result);
}

// 좋음 — 짧은 트랜잭션 두 번으로 분리
public void generate(String tripId) {
    var computed = txService.calculateAndMarkGenerating(tripId);
    var result = llmClient.call(computed);          // 트랜잭션 밖
    txService.saveResult(tripId, result);
}
```

---

## 5. 예외 처리

### 계층

```
MumeomException (abstract)
├── BusinessException      422 — 비즈니스 규칙 위반
├── NotFoundException      404
├── ForbiddenException     403
├── ConflictException      409 — 중복, 잘못된 상태 전이
└── InvalidRequestException 400
```

```java
public class TripNotFoundException extends NotFoundException {
    public TripNotFoundException(String tripId) {
        super(ErrorCode.TRIP_NOT_FOUND, "여행을 찾을 수 없습니다");
    }
}
```

### 핸들러

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MumeomException.class)
    public ResponseEntity<ApiResponse<Void>> handle(MumeomException e) {
        log.warn("business error: code={}, userId={}", e.code(), currentUserId());
        return ResponseEntity.status(e.status())
                             .body(ApiResponse.error(e.code(), e.getMessage()));
    }
}
```

**로그에 개인정보를 넣지 않는다.** 이메일·닉네임·점수 대신 `user_id`를 쓴다.

**응답에 스택트레이스나 SQL을 노출하지 않는다.**

---

## 6. DTO

```
요청   {Domain}{Action}Request     CourseRecordCreateRequest
응답   {Domain}{Action}Response    TripDetailResponse
내부   {Domain}Command / Result    도메인 전달용
```

`record`를 쓴다. 엔티티를 그대로 응답에 노출하지 않는다.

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

---

## 7. Lombok

```
허용   @Getter, @Builder, @RequiredArgsConstructor, @Slf4j
금지   @Data, @Setter, @AllArgsConstructor
```

`@Data`는 `equals`/`hashCode`/`toString`을 자동 생성해 예상치 못한 동작을 만들고, `toString`이 개인정보를 로그에 흘린다.

---

## 8. ID 생성

```java
String id = Ulid.next();   // char(26)
```

DB 시퀀스나 `AUTO_INCREMENT`를 쓰지 않는다. INSERT 전에 ID를 알 수 있어야 하고, 규모가 노출되면 안 된다.

---

## 9. 날짜·시간

```java
// 이벤트 시각 — UTC 저장
OffsetDateTime.now(ZoneOffset.UTC)

// 체감 날짜 — 로컬 기준
LocalDate.now(ZoneId.of("Asia/Seoul"))
```

**둘을 섞지 않는다.** `record_date`, `log_date`, `start_date`는 `LocalDate`이고 `created_at`, `recorded_at`은 `OffsetDateTime`이다.

```java
// 나쁨 — 자정 근처 기록이 하루 밀린다
LocalDate today = LocalDate.now(ZoneOffset.UTC);

// 좋음
LocalDate today = LocalDate.now(KST);
```

---

## 10. 배치

```
@Scheduled 는 batch 패키지에만
ShedLock으로 멀티 인스턴스 중복 실행 차단
작업 결과를 api_sync_log 에 기록
```

```java
@Scheduled(cron = "0 0 4 * * *")
@SchedulerLock(name = "syncFacilities", lockAtMostFor = "30m")
public void syncFacilities() { ... }
```

**큐 소비는 `FOR UPDATE SKIP LOCKED`로 한다.**

```xml
<select id="pollPending" resultMap="notificationMap">
    SELECT * FROM notifications
     WHERE status = 'PENDING' AND scheduled_at &lt;= now()
     ORDER BY scheduled_at
     FOR UPDATE SKIP LOCKED
     LIMIT #{limit}
</select>
```

---

## 11. 이 프로젝트에서 자주 틀리는 것

| 상황 | 잘못 | 올바름 |
|---|---|---|
| 사진 수신 | `MultipartFile` 파라미터 | `photoLocalKey` 문자열 |
| 리포트 생성 | 동기 API에서 LLM 호출 | 202 반환 후 워커 처리 |
| 점수 계산 | LLM 프롬프트에 계산 지시 | 서버 계산 후 결과만 전달 |
| 여행 상태 | `REPORTED` 사용 | `report_generation_jobs.status` |
| 감정 태그 | 콤마 문자열 컬럼 | `course_record_emotions` 행 |
| 프로그램 재파싱 | DELETE 후 INSERT | `source_key` UPSERT |
| 설문 비교 | 여행 후 − 여행 전 | 문항이 달라 계산 금지 |
| 컬럼명 | `score_body` | `score_body_relaxation` |
| 테이블명 | `trip_courses` | `trip_itinerary_items` |
| 시설 동기화 | 전 컬럼 UPDATE | 큐레이션 컬럼 제외 |

---

## 12. 코드 리뷰 체크리스트

```
□ 의료 표현(진단·처방·치료)이 없는가
□ 개인정보가 로그에 남지 않는가
□ 사진 바이너리를 받는 코드가 없는가
□ 외부 API 호출이 트랜잭션 밖에 있는가
□ 사용자 리소스 접근에 소유권 검사가 있는가
□ SELECT * 를 쓰지 않았는가
□ 스키마 변경에 Flyway 파일이 포함됐는가
□ 계산 로직에 테스트가 있는가
```
