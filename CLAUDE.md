# CLAUDE.md

Claude Code가 이 저장소에서 작업할 때의 진입 문서다.

---

## 먼저 읽을 것

**`AGENTS.md`가 공통 지침이다. 이 파일보다 먼저 읽는다.**
절대 규칙(의료 표현 금지 · 사진 비저장 · 숫자는 서버 계산 · 개인정보 로깅 금지 · 삭제 대신 비활성화)은 전부 거기 있다.

이 파일은 Claude Code에서만 필요한 내용만 담는다.

---

## 탐색 순서

새 작업을 시작할 때 이 순서로 컨텍스트를 확보한다. 전체 코드를 읽지 않는다.

```
1. AGENTS.md                     절대 규칙 · 스택
2. 작업 영역의 문서               docs/ 중 해당하는 것
3. backend/AGENTS.md             백엔드 작업이면
4. 대상 도메인 패키지만           예: backend/src/main/java/.../trip/
5. 관련 매퍼 XML                  resources/mapper/*.xml
```

`docs/`는 6개 파일로 나뉘어 있다. 전부 읽지 말고 작업에 해당하는 것만 연다.

---

## 스키마를 확인해야 할 때

DDL 정본은 저장소 밖 산출물이다. 스키마 질문은 다음 순서로 확인한다.

```
1. backend/src/main/resources/db/migration/   Flyway 파일 (실제 적용된 상태)
2. docs/DATABASE.md                           설계 원칙과 테이블 목록
```

**추측으로 컬럼명을 쓰지 않는다.** 특히 다음은 자주 틀리는 지점이다.

```
score_body        (X)  → score_body_relaxation
score_mind        (X)  → score_mental_calm
score_energy      (X)  → score_vitality
score_refresh     (X)  → score_recovery_sense
trip_courses      (X)  → trip_itinerary_items  (코스+장소 통합됨)
healing_surveys   (X)  → trip_survey_responses (전/후 분리됨)
```

---

## 작업 방식

### 계획을 먼저 말한다

3개 이상 파일을 건드리는 작업은 먼저 변경 계획을 요약하고 확인을 받는다. 특히 다음은 반드시 사전 확인한다.

- DB 스키마 변경 (마이그레이션 추가)
- 공통 응답 포맷·예외 처리 변경
- 인증·동의 흐름 변경
- 외부 API(TourAPI, LLM) 연동 방식 변경

### 한 번에 하나씩

여러 도메인을 동시에 수정하지 않는다. `trip` 작업 중이면 `report`는 건드리지 않는다.

### 검증까지가 작업이다

코드를 쓴 뒤 아래를 실행하고 결과를 보고한다.

```bash
./gradlew compileJava        # 컴파일
./gradlew test --tests "*관련테스트*"
```

컴파일이 안 되는 코드를 완료로 보고하지 않는다.

---

## 자주 하는 실수

| 상황 | 잘못된 접근 | 올바른 접근 |
|---|---|---|
| 사진 업로드 요청 | multipart 엔드포인트 추가 | `photoLocalKey` 문자열만 받음 |
| 리포트 생성 | 동기 API에서 LLM 호출 | 202 반환 후 워커가 처리 |
| 점수 계산 | LLM 프롬프트에 계산 지시 | 서버에서 계산해 결과만 전달 |
| 여행 상태 | `REPORTED` 사용 | 리포트 상태는 `report_generation_jobs` |
| 감정 태그 저장 | 콤마 문자열 컬럼 | `course_record_emotions` 행 |
| 프로그램 재파싱 | DELETE 후 INSERT | `source_key` 기준 UPSERT |
| 여행 전후 설문 비교 | 후 − 전 차이 계산 | 문항이 달라 차이값 계산 금지 |

---

## 참고 산출물

저장소 밖에 설계 원본이 있다. 필요하면 요청한다.

```
mumeom_schema_v4.sql       PostgreSQL DDL 정본 (35 테이블)
mumeom_db_v4.xlsx          DB 설계서
REVIEW_DECISIONS.md        설계 판정 근거 — "왜 이렇게 됐나"가 필요할 때
```
