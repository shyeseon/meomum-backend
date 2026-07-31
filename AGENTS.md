# AGENTS.md

머뭄(Mumeom) 프로젝트에서 작업하는 모든 AI 코딩 도구가 따르는 공통 지침이다.
Claude Code · Cursor · GitHub Copilot 등 도구 종류와 무관하게 적용된다.

---

## 프로젝트 한 줄 요약

여행 전후의 몸과 마음 상태를 기록하면 회복의 변화를 측정해 보여주는 웰니스 여행 앱.
사용자가 스스로 보고한 주관적 상태를 다루며, **의료 서비스가 아니다.**

---

## 절대 규칙

아래는 위반 시 되돌리기 어렵거나 법적 문제가 되는 항목이다. 예외 없이 지킨다.

### 1. 의료 표현 금지

이 서비스는 진단하지 않고 처방하지 않는다. 코드·주석·API 응답·사용자 문구 어디에도 다음 표현을 쓰지 않는다.

| 금지 | 사용 |
|---|---|
| 진단(diagnosis), 처방(prescription) | 상태 체크, 추천 |
| 주치의, 닥터 | 가이드 |
| 치료 효과, 치유 효과 | 체감 변화 |
| 증상, 질환 | 상태, 컨디션 |

### 2. 사진을 서버에 저장하지 않는다

기록 사진은 사용자 기기에만 있다. 서버는 참조 키(`photo_local_key`)만 받는다.

```
금지: 사진 바이너리를 받는 API, multipart 업로드, S3 업로드 로직
금지: 외부 LLM API에 이미지 전달
예외: 프로필 사진만 오브젝트 스토리지 저장 (profile_image_object_key)
```

### 3. 숫자는 서버가 계산한다

AI(LLM)는 해석과 문장화만 한다. 점수·평균·변화량을 LLM에게 계산시키지 않는다.

```
서버 → computed_json (모든 수치 계산 완료)
LLM  → report_json   (문장만)
검증 → 응답의 숫자가 computed_json에 없으면 폴백 처리
```

### 4. 개인정보를 로그에 남기지 않는다

```
금지: 이메일, 닉네임, 상태 점수, 감정 태그, 후기 텍스트를 로그로 출력
사용: user_id(ULID)만 기록
```

### 5. 삭제 대신 비활성화

외부 수집 데이터(`facilities`, `programs`)는 물리 삭제하지 않는다. `is_active = false`로 처리한다. 물리 삭제하면 사용자의 과거 일정이 조용히 깨진다.

---

## 기술 스택 (확정값, 임의 변경 금지)

| 구분 | 확정 |
|---|---|
| Language | Java 21 LTS |
| Framework | Spring Boot 4.1.x |
| Build | Gradle Kotlin DSL |
| DB | PostgreSQL 18 |
| Persistence | MyBatis (단일 — JPA 혼용 금지) |
| Migration | Flyway |
| Security | Spring Security 7 |
| API 문서 | Springdoc OpenAPI |
| Test | JUnit 6, Testcontainers |

**주의** — 인터넷 예제 대부분이 Spring Boot 3.x 기준이다. Security 설정과 테스트 슬라이스는 4.x에서 다르게 동작할 수 있으니 공식 문서를 우선한다. `MockBean`·`SpyBean`은 4.0에서 제거됐다.

---

## 디렉토리 맵

```
/                     루트 문서
├── AGENTS.md         이 파일 — 공통 지침
├── CLAUDE.md         Claude Code 진입점
├── BACKEND.md        백엔드 기능·도메인 명세
├── README.md         실행 방법
├── docs/             상세 규칙
│   ├── ARCHITECTURE.md
│   ├── DATABASE.md
│   ├── API_CONVENTIONS.md
│   ├── SURVEY_RULES.md
│   ├── SECURITY.md
│   └── TESTING.md
├── backend/
│   ├── AGENTS.md     백엔드 세부 지침
│   └── src/
└── frontend/
    ├── AGENTS.md     프론트엔드 세부 지침
    └── src/
```

---

## 작업 전 확인

작업 영역에 따라 아래 문서를 먼저 읽는다.

| 작업 | 필독 |
|---|---|
| DB 스키마 변경 | `docs/DATABASE.md` |
| API 추가·수정 | `docs/API_CONVENTIONS.md` |
| 설문·점수 계산 | `docs/SURVEY_RULES.md` |
| 인증·동의·개인정보 | `docs/SECURITY.md` |
| 테스트 작성 | `docs/TESTING.md` |
| 백엔드 코드 | `backend/AGENTS.md` |
| 프론트엔드 코드 | `frontend/AGENTS.md` |

---

## 커밋 규칙

```
feat(scope): 기능 추가
fix(scope): 버그 수정
refactor(scope): 동작 변경 없는 구조 개선
docs(scope): 문서
test(scope): 테스트
chore(scope): 빌드·설정

scope 예시: auth, trip, survey, report, feed, batch
```

DB 스키마를 바꾸는 커밋에는 Flyway 마이그레이션 파일이 반드시 포함돼야 한다.

---

## 하지 말아야 할 일

- **스키마를 임의로 바꾸지 않는다.** `mumeom_schema_v4.sql`이 정본이다. 변경이 필요하면 먼저 제안하고 승인을 받는다
- **FK를 임의로 추가하지 않는다.** FK 정책은 의도적으로 설계됐다 (`docs/DATABASE.md` 참조)
- **엔티티에 Lombok `@Data`를 쓰지 않는다.** `@Getter` + 명시적 생성자를 쓴다
- **`SELECT *`를 쓰지 않는다.** 컬럼을 명시한다
- **테스트 없이 비즈니스 로직을 추가하지 않는다.** 특히 점수 계산 로직
