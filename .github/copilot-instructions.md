# GitHub Copilot 지침

머뭄(Mumeom) — 여행 전후의 몸과 마음 상태를 기록해 회복의 변화를 보여주는 웰니스 여행 앱.
사용자 자기보고 데이터를 다루며 **의료 서비스가 아니다.**

전체 지침은 `AGENTS.md`, 상세 규칙은 `docs/`에 있다.

## 절대 규칙

### 의료 표현을 쓰지 않는다

코드·주석·문자열·API 응답 어디에도 다음을 쓰지 않는다.

- 진단(diagnosis), 처방(prescription) → 상태 체크, 추천
- 주치의, 닥터 → 가이드
- 치료 효과, 치유 효과 → 체감 변화
- 증상, 질환 → 상태, 컨디션

### 사진을 서버에 저장하지 않는다

기록 사진은 사용자 기기에만 있다. 서버는 `photoLocalKey`(UUID)만 받는다.

- `MultipartFile` 파라미터를 만들지 않는다
- FormData/multipart 요청을 만들지 않는다
- LLM API에 이미지를 전달하지 않는다
- 프로필 사진만 예외 (오브젝트 스토리지, URL이 아닌 object_key 저장)

### 숫자는 서버가 계산한다

- 서버가 모든 점수·평균·변화량을 계산해 `computed_json`으로 만든다
- LLM은 그 숫자를 해석해 문장만 만든다
- LLM 응답에 `computed_json`에 없는 숫자가 있으면 폴백 처리한다
- 클라이언트도 계산하지 않는다

### 개인정보를 로그에 남기지 않는다

이메일·닉네임·상태 점수·감정 태그·후기 텍스트·좌표를 로그에 쓰지 않는다.
`user_id`(ULID)만 기록한다.

### 삭제 대신 비활성화

외부 수집 데이터(`facilities`, `programs`)를 물리 삭제하지 않는다.
`is_active = false`로 처리한다.

## 기술 스택

Java 21 · Spring Boot 4.1.x · Gradle Kotlin DSL · PostgreSQL 18 ·
MyBatis(단일, JPA 혼용 금지) · Flyway · Spring Security 7 · JUnit 6 · Testcontainers

Spring Boot 4.x는 Spring Framework 7 · Jackson 3 · JUnit 6 기반이다.
`@MockBean`·`@SpyBean`은 4.0에서 제거됐다. 3.x 기준 예제를 그대로 쓰지 않는다.

## 코드 스타일

- Lombok은 `@Getter`, `@Builder`, `@RequiredArgsConstructor`, `@Slf4j`만 사용. `@Data`·`@Setter` 금지
- DTO는 `record`
- ID는 ULID `char(26)`. AUTO_INCREMENT 사용 안 함
- `@Transactional`은 Service에만. 외부 API 호출을 트랜잭션 안에 두지 않음
- SQL은 MyBatis XML. `SELECT *` 금지, `${param}` 금지

## 도메인 용어

```
wellness_type       FOREST / WATER / INNER / ACTIVITY
trips.status        DRAFT / PLANNED / ONGOING / COMPLETED / CANCELLED
                    (REPORTED 없음 — 리포트 상태는 별도 테이블)
item_type           PROGRAM / RESTAURANT / TOUR_SPOT / STAY / TRANSPORT / CUSTOM
record_phase        BEFORE / AFTER
consent_type        TERMS / PRIVACY / SENSITIVE_HEALTH / AI_PROCESSING /
                    LOCATION / SHARE / MARKETING
```

## 자주 틀리는 이름

```
score_body      →  score_body_relaxation
score_mind      →  score_mental_calm
score_energy    →  score_vitality
score_refresh   →  score_recovery_sense
trip_courses    →  trip_itinerary_items
trip_places     →  trip_itinerary_items
healing_surveys →  trip_survey_responses
```

## 계산 규칙

- 4축 변화량 = AFTER − BEFORE. **음수 허용** (오류 아님)
- 한쪽 기록이 없으면 계산하지 않고 `INCOMPLETE` 처리
- 여행 전 설문과 후 설문은 문항이 달라 **차이값을 계산하지 않는다**
- 유형 점수는 정규화 필수 (유형별 최대 점수가 다름)
- 채점 설정은 코드 상수가 아니라 `survey_definitions.scoring_config`에서 읽는다
