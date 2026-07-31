# API 규칙

---

## 1. 기본

```
Base URL   /api/v1
인증       Authorization: Bearer {accessToken}
Content    application/json; charset=UTF-8
```

---

## 2. 엔드포인트 명명

```
리소스는 복수형 명사        /trips, /facilities, /notifications
행위는 HTTP 메서드로        POST /trips  (O)   POST /createTrip  (X)
중첩은 2단계까지            /trips/{id}/items/{itemId}
                          3단계가 필요하면 설계를 다시 본다
```

**예외적으로 동사를 쓰는 경우** — 리소스 생성으로 표현하기 어려운 상태 전이

```
PATCH /trips/{id}/status                    상태 전이
PATCH /shared-records/{id}/visibility       공개/숨김 전환
POST  /trips/from-program/{programId}       특수 생성 경로
```

---

## 3. 응답 포맷

모든 응답은 동일한 봉투를 쓴다.

```json
// 성공
{
  "success": true,
  "data": { },
  "error": null
}

// 실패
{
  "success": false,
  "data": null,
  "error": {
    "code": "TRIP_NOT_FOUND",
    "message": "여행을 찾을 수 없습니다"
  }
}
```

**목록 응답**

```json
{
  "success": true,
  "data": {
    "items": [ ],
    "page": { "number": 0, "size": 20, "totalElements": 174, "totalPages": 9 }
  },
  "error": null
}
```

**커서 페이징** (피드처럼 계속 추가되는 목록)

```json
{
  "success": true,
  "data": {
    "items": [ ],
    "nextCursor": "01J8XYZ...",
    "hasNext": true
  }
}
```

---

## 4. HTTP 상태 코드

| 코드 | 사용 |
|---|---|
| 200 | 조회·수정 성공 |
| 201 | 생성 성공 (Location 헤더 포함) |
| 202 | **비동기 작업 접수** — 리포트 생성 |
| 204 | 삭제 성공 |
| 400 | 요청 형식·검증 실패 |
| 401 | 인증 실패·토큰 만료 |
| 403 | 권한 없음 (남의 여행 접근 등) |
| 404 | 리소스 없음 |
| 409 | 상태 충돌 (중복 제출, 잘못된 상태 전이) |
| 422 | 비즈니스 규칙 위반 |
| 429 | 요청 한도 초과 |
| 500 | 서버 오류 |

**202를 쓰는 곳은 리포트 생성 하나다.**

```
POST /trips/{id}/reports  → 202 { "jobId": "01J...", "status": "PENDING" }
GET  /trips/{id}/reports  → 200 { "status": "GENERATING" | "SUCCEEDED" | ... }
```

---

## 5. 오류 코드

`{도메인}_{상황}` 형식. 대문자 스네이크.

### 공통

```
INVALID_REQUEST          요청 형식 오류
VALIDATION_FAILED        필드 검증 실패
UNAUTHORIZED             인증 필요
FORBIDDEN                권한 없음
NOT_FOUND                리소스 없음
INTERNAL_ERROR           서버 오류
```

### 도메인별

```
account
  EMAIL_ALREADY_EXISTS       이미 가입된 이메일
  INVALID_CREDENTIALS        로그인 실패
  TOKEN_EXPIRED              토큰 만료
  TOKEN_REUSE_DETECTED       Refresh Token 재사용 감지 (전체 폐기됨)
  REQUIRED_CONSENT_MISSING   필수 동의 누락
  PASSWORD_POLICY_VIOLATION  비밀번호 정책 위반

trip
  TRIP_NOT_FOUND
  TRIP_INVALID_STATUS        잘못된 상태 전이
  ITINERARY_ITEM_NOT_FOUND
  PROGRAM_NOT_AVAILABLE      비활성·미검수 프로그램

record
  RECORD_ALREADY_EXISTS      같은 코스·시점 기록 중복
  RECORD_INVALID_SCORE       0~100 범위 밖

survey
  SURVEY_ALREADY_SUBMITTED   같은 여행·시점 중복 제출
  SURVEY_INVALID_ANSWER      문항 수 불일치, 범위 밖
  SURVEY_VERSION_MISMATCH    비활성 버전으로 제출

report
  REPORT_GENERATION_IN_PROGRESS   이미 생성 중
  REPORT_NOT_READY                아직 생성 안 됨
  REPORT_DATA_INSUFFICIENT        기록이 부족해 생성 불가

feed
  SHARE_CONSENT_REQUIRED     SHARE 동의 필요
  SHARE_ALREADY_EXISTS       이미 공개된 여행
  REVIEW_CONTAINS_PII        후기에 개인정보 패턴 검출
```

**오류 메시지는 사용자에게 그대로 보여줄 수 있는 한국어로 쓴다.** 스택트레이스나 SQL을 노출하지 않는다.

---

## 6. 검증

Bean Validation을 DTO에 붙인다. Service에서 다시 검증하지 않는다.

```java
public record CourseRecordRequest(
    @NotNull RecordPhase phase,
    @Min(0) @Max(100) Integer scoreBodyRelaxation,
    @Min(0) @Max(100) Integer scoreMentalCalm,
    @Min(0) @Max(100) Integer scoreVitality,
    @Min(0) @Max(100) Integer scoreRecoverySense,
    List<String> emotionTags,
    @Size(max = 100) String photoLocalKey,
    @Size(max = 500) String memo
) {}
```

**비즈니스 규칙 검증은 도메인에서** 한다.

```
형식 검증    DTO (@Min, @NotNull)         → 400
비즈니스     도메인/서비스                  → 422
```

---

## 7. 날짜·시간 표현

```json
{
  "createdAt": "2026-07-30T14:23:11+09:00",   // 이벤트 시각 — ISO 8601, 오프셋 포함
  "recordDate": "2026-07-30",                 // 체감 날짜 — 날짜만
  "startTime": "14:00"                        // 시각만
}
```

서버는 UTC로 저장하고 응답 시 KST로 변환한다. 클라이언트는 오프셋을 그대로 신뢰한다.

---

## 8. 페이징·정렬

```
GET /facilities?page=0&size=20&sort=recommended
```

| 파라미터 | 기본값 | 비고 |
|---|---|---|
| `page` | 0 | 0부터 |
| `size` | 20 | 최대 100 |
| `sort` | 도메인별 | `recommended`, `latest`, `delta` 등 명명된 정렬만 허용 |

**임의 컬럼 정렬을 허용하지 않는다.** `sort=user_id` 같은 요청으로 인덱스 없는 정렬이 돌면 안 된다.

---

## 9. 민감 데이터 응답 규칙

### 피드 응답에 절대 포함하지 않는 것

```
사진 · 실명 · 닉네임 · 일 단위 날짜 · user_id
```

```json
// 올바른 피드 응답
{
  "shareId": "01J...",
  "wellnessType": "FOREST",
  "wellnessTypeLabel": "숲에 머무는 사람",
  "deltas": { "bodyRelaxation": 22, "mentalCalm": 34,
              "vitality": 19, "recoverySense": 27 },
  "reviewText": "호흡 명상 끝나고 나올 때 머릿속이 조용해졌어요",
  "visitedYm": "2026-06",
  "facilityName": "국립제천 치유의 숲"
}
```

### 유형 결과에 고지 포함

```json
{
  "wellnessType": "FOREST",
  "scores": { "forest": 82.4, ... },
  "surveyVersion": "WELLNESS_TYPE_V1",
  "scoringVersion": "V1",
  "disclaimer": "선호 성향 참고 결과이며 의료적·심리학적 진단이 아닙니다."
}
```

### 설문 문항 응답에 가중치를 넣지 않는다

```json
// 올바름 — 선택지 텍스트만
{ "questionCode": "TYPE_Q1", "questionText": "...",
  "options": [ { "code": "A", "text": "햇살이 스며드는 조용한 숲속" } ] }

// 금지 — 가중치 노출
{ "options": [ { "code": "A", "type": "FOREST", "score": 8.96 } ] }
```

---

## 10. 사진 관련 API 규칙

**서버는 사진 바이너리를 받지 않는다.**

```java
// 금지
@PostMapping(consumes = MULTIPART_FORM_DATA_VALUE)
public void upload(@RequestPart MultipartFile photo) { }

// 올바름 — 기기가 발급한 키만
public record CourseRecordRequest(
    String photoLocalKey,   // UUID
    String deviceId,        // 어느 기기에 있는지
    ...
) {}
```

프로필 사진만 예외다. 이 경우에도 URL이 아니라 오브젝트 키를 저장하고, 조회 시 URL을 조립한다.

---

## 11. 내부 API

배치 트리거 등 운영용 엔드포인트는 분리한다.

```
/internal/**    운영자 전용. 외부 노출 금지 (네트워크 레벨 차단)
/actuator/**    헬스체크·메트릭
```

---

## 12. API 문서

Springdoc OpenAPI로 자동 생성한다.

```java
@Operation(summary = "코스 전/후 상태 기록",
           description = "사진은 photoLocalKey(기기 UUID)만 받는다. 바이너리는 받지 않는다.")
@ApiResponse(responseCode = "201", description = "기록 생성")
@ApiResponse(responseCode = "409", description = "같은 코스·시점 기록이 이미 존재")
```

**모든 public 엔드포인트에 `@Operation`을 붙인다.** 특히 비직관적인 제약(사진 비저장, 비동기 처리)은 description에 명시한다.
