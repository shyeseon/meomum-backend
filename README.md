# 머뭄 (Mumeom)

> 잠시, 숲의 호흡에 머무르는 여행

여행 전후의 몸과 마음 상태를 기록하면 회복의 변화를 측정해 보여주는 웰니스 여행 앱입니다.
한국관광공사 웰니스 관광 데이터를 기반으로 맞춤 코스를 추천하고, 코스마다 전후 상태를 기록해 회복 리포트를 만듭니다.

---

## 이런 앱입니다

```
웰니스 유형 체크  →  맞춤 코스 추천  →  일정 만들기
                                          ↓
     회복 리포트  ←  여행 후 설문  ←  코스별 전후 기록
```

**기록은 모두 비공개입니다.** 사진은 기기에만 저장되고 서버로 전송되지 않습니다.
공개는 사용자가 선택했을 때만, 사진 없이 회복 수치와 후기만 익명으로 공유됩니다.

---

## 기술 스택

| 구분 | 사용 |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 |
| Build | Gradle (Kotlin DSL) |
| Database | PostgreSQL 18 |
| Persistence | MyBatis |
| Migration | Flyway |
| API 문서 | Springdoc OpenAPI |
| Test | JUnit 6, Testcontainers |

---

## 로컬 실행

### 사전 준비

```bash
java -version     # 21 이상
docker -v         # PostgreSQL 컨테이너용
```

환경 변수 키 목록은 [`backend/.env.example`](backend/.env.example)에 정리되어 있다. 값을 채운 뒤
`backend/src/main/resources/application-local.yml`로 옮기거나(예시: `application-local.yml.example`),
배포 환경의 시크릿 매니저에 등록한다.

> Gradle Wrapper 바이너리(`gradlew`, `gradle-wrapper.jar`)는 이 스캐폴드에 포함되어 있지 않다.
> 로컬에 Gradle이 설치되어 있다면 `cd backend && gradle wrapper --gradle-version 8.12`로 한 번 생성한다.

### 1. DB 띄우기

```bash
docker run -d --name mumeom-db \
  -e POSTGRES_DB=mumeom \
  -e POSTGRES_USER=mumeom \
  -e POSTGRES_PASSWORD=mumeom \
  -p 5432:5432 \
  postgres:18
```

### 2. 환경 변수

`backend/src/main/resources/application-local.yml`을 만들거나 환경 변수로 넘깁니다.

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/mumeom
    username: mumeom
    password: mumeom

mumeom:
  tour-api:
    service-key: ${TOUR_API_KEY}
  llm:
    api-key: ${LLM_API_KEY}
    model: ${LLM_MODEL}
  jwt:
    secret: ${JWT_SECRET}
```

| 변수 | 설명 | 발급 |
|---|---|---|
| `TOUR_API_KEY` | 한국관광공사 TourAPI 서비스 키 | 공공데이터포털 |
| `LLM_API_KEY` | 리포트 생성용 LLM API 키 | |
| `JWT_SECRET` | 최소 32바이트 랜덤 문자열 | |

### 3. 실행

```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=local'
```

Flyway가 기동 시 스키마를 자동 적용합니다.

```
API 문서   http://localhost:8080/swagger-ui.html
헬스체크   http://localhost:8080/actuator/health
```

### 4. 초기 데이터

```bash
# 웰니스 시설 동기화 (TourAPI 174개소)
curl -X POST http://localhost:8080/internal/batch/sync-facilities

# 프로그램 파싱
curl -X POST http://localhost:8080/internal/batch/parse-programs
```

---

## 테스트

```bash
./gradlew test                      # 전체
./gradlew test --tests "*Survey*"   # 특정
./gradlew jacocoTestReport          # 커버리지
```

Testcontainers를 쓰므로 Docker가 실행 중이어야 합니다.

---

## 문서

| 문서 | 내용 |
|---|---|
| [AGENTS.md](AGENTS.md) | AI 도구 공통 개발 지침 · 절대 규칙 |
| [BACKEND.md](BACKEND.md) | 백엔드 기능·도메인 명세 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 아키텍처 |
| [docs/DATABASE.md](docs/DATABASE.md) | DB 설계 원칙 |
| [docs/API_CONVENTIONS.md](docs/API_CONVENTIONS.md) | API 규칙 |
| [docs/SURVEY_RULES.md](docs/SURVEY_RULES.md) | 설문 문항·계산식 |
| [docs/SECURITY.md](docs/SECURITY.md) | 인증·개인정보 |
| [docs/TESTING.md](docs/TESTING.md) | 테스트 기준 |

---

## 데이터 출처

한국관광공사 TourAPI 웰니스 관광 정보 (공공데이터포털)

---

## 고지

이 서비스가 제공하는 상태 점수와 유형 결과는 사용자의 주관적 기록에 기반한 참고 정보이며, 의료적 진단이나 전문 상담을 대체하지 않습니다.
