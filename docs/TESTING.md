# 테스트 기준

> JUnit 6 · Testcontainers · AssertJ
> Spring Boot 4.x는 JUnit 6 기반이다. `@MockBean`·`@SpyBean`은 제거됐다.

---

## 1. 무엇을 반드시 테스트하는가

우선순위가 있다. 커버리지 숫자보다 **틀렸을 때 조용히 잘못된 결과를 내는 것**을 먼저 덮는다.

### 필수 (없으면 머지하지 않는다)

```
1. 점수 계산 로직        유형 판정 · 4축 변화량 · 설문 환산
2. 상태 전이            여행 상태 · 리포트 작업 상태
3. 동의·권한 검증        필수 동의 누락 · 소유권 확인
4. 파싱 로직            expguide 파서 · source_key 안정성
5. 부분 인덱스 제약      이메일 유일성 · 현재 유형 1건 · 중복 기록
```

### 권장

```
Mapper 쿼리 (Testcontainers)
배치 UPSERT 동작
알림 멱등성
```

### 하지 않아도 되는 것

```
단순 위임만 하는 Controller
Getter/Setter
프레임워크 동작 자체
```

---

## 2. 테스트 종류

| 종류 | 대상 | 도구 |
|---|---|---|
| 단위 | 도메인 계산 로직 | JUnit만. Spring 컨텍스트 없음 |
| Mapper | SQL·제약조건 | `@MybatisTest` + Testcontainers |
| 통합 | API 흐름 | `@SpringBootTest` + Testcontainers |

**단위 테스트를 최대한 많이 쓴다.** 계산 로직이 도메인에 있으면 Spring 없이 검증할 수 있고 빠르다.

```java
class CourseRecordPairTest {
    @Test
    void 변화량은_음수를_허용한다() {
        var before = record(60, 70, 50, 55);
        var after  = record(40, 65, 45, 50);

        var delta = CourseRecordPair.of(before, after).delta();

        assertThat(delta.bodyRelaxation()).isEqualTo(-20);
    }

    @Test
    void 한쪽이_없으면_INCOMPLETE() {
        var pair = CourseRecordPair.of(record(60, 70, 50, 55), null);

        assertThat(pair.comparisonStatus()).isEqualTo(INCOMPLETE);
        assertThatThrownBy(pair::delta).isInstanceOf(IncompleteComparisonException.class);
    }
}
```

---

## 3. 반드시 있어야 할 테스트 케이스

### 3.1 유형 판정

```
□ 정규화가 적용된다 (유형별 max score가 다름을 반영)
□ 동점 시 환경 선호 문항으로 판정
□ 재검사 시 기존 결과가 is_current=false
□ 같은 사용자에 is_current=true가 2건이면 DB가 막는다
□ scoring_config 변경 시 raw_answers_json으로 재계산 가능
```

### 3.2 4축 변화량

```
□ 변화량 = AFTER - BEFORE
□ 음수 허용 — 예외가 아니다
□ BEFORE 없음 → INCOMPLETE, 계산 안 함
□ AFTER 없음 → INCOMPLETE
□ 종합 = 4축 평균
□ 0 미만·100 초과 입력은 DB CHECK에서 거부
```

### 3.3 회복 경험 설문

```
□ 환산식 (raw - 1) / 6 * 100 이 정확
□ 1점 → 0, 7점 → 100, 4점 → 50
□ BEFORE 응답에 immersion_score를 넣으면 DB CHECK 거부
□ AFTER 응답에 anticipation_score를 넣으면 DB CHECK 거부
□ 같은 여행·시점 중복 제출 거부
□ full_profile_score는 전후 모두 제출된 뒤에만 계산
□ 전후 차이값을 계산하는 코드가 없다
```

마지막 항목은 코드 리뷰로 확인한다. 잘못된 계산이 들어가면 테스트가 아니라 설계 위반이다.

### 3.4 파서

```
□ 슬래시 구분    "A / B / C" → 3건
□ 줄바꿈 구분    "· A\n· B" → 2건
□ 콤마 구분      "A, B" → 2건
□ 괄호 안 목록   "프로그램(A, B 등) 운영" → A, B
□ 빈 값          null·"" → 0건 (호출부가 시설명으로 대체)
□ 노이즈 제거    "운영", "문의" 단독 → 제외
□ HTML 태그      <br>, <p> 제거
□ 신뢰도         "14:00 입장" → 0.3, "숲길 명상" → 0.9
□ source_key     같은 시설·같은 이름 → 같은 키 (재실행 안정성)
□ 이름 앞뒤 공백만 다름 → 같은 키
```

`source_key` 안정성 테스트가 특히 중요하다. 이게 깨지면 배치 실행마다 `program_id`가 바뀌어 사용자 일정 참조가 끊어진다.

### 3.5 동의·권한

```
□ 필수 동의 4종 중 하나라도 없으면 가입 거부
□ SHARE 동의 없이 공개 시도 → 403
□ SHARE 철회 시 기존 공개 기록이 HIDDEN_BY_CONSENT
□ 재동의해도 자동으로 PUBLIC 되지 않는다
□ 남의 여행 조회 → 403
□ 남의 기록 수정 → 403
```

### 3.6 인증

```
□ Refresh Rotation — 재발급 시 기존 토큰 무효
□ 무효 토큰 재사용 → 해당 사용자 전 토큰 폐기
□ 탈퇴 계정 이메일로 재가입 가능
□ 대소문자만 다른 이메일 중복 가입 거부
□ 비밀번호 변경 시 전 토큰 폐기
```

### 3.7 리포트 비동기

```
□ POST → 202, jobId 반환
□ 이미 PENDING/GENERATING이면 중복 생성 거부 (DB 부분 인덱스)
□ LLM 응답에 없는 숫자 → 폴백
□ 3회 실패 → FALLBACK 상태로 템플릿 생성
□ 설문 미응답 → PARTIAL
□ GET은 저장본만 반환 (재생성하지 않음)
```

### 3.8 사진 정책

```
□ 사진 바이너리를 받는 엔드포인트가 존재하지 않는다
□ LLM 요청 페이로드에 이미지 필드가 없다
□ photoLocalKey는 문자열로만 저장된다
```

앞의 두 항목은 아키텍처 테스트로 강제할 수 있다.

---

## 4. Testcontainers

```java
@Testcontainers
abstract class DatabaseTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:18")
            .withDatabaseName("mumeom_test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
```

**H2를 쓰지 않는다.** 부분 인덱스, `jsonb`, `timestamptz`가 H2에서 다르게 동작하거나 지원되지 않는다. 이 프로젝트는 그 기능들에 정합성을 의존하므로 실제 PostgreSQL로 테스트한다.

Flyway 마이그레이션이 컨테이너에 그대로 적용되므로 스키마 변경도 함께 검증된다.

---

## 5. 테스트 데이터

### 픽스처

```java
public final class Fixtures {

    public static Trip trip(String userId) {
        return Trip.builder()
            .tripId(Ulid.next())
            .userId(userId)
            .tripTitle("축령산 숲치유")
            .status(TripStatus.PLANNED)
            .startDate(LocalDate.of(2026, 6, 13))
            .endDate(LocalDate.of(2026, 6, 14))
            .build();
    }

    public static CourseRecord record(RecordPhase phase, int... scores) { ... }
}
```

**실제 데이터를 테스트에 쓰지 않는다.** 특히 실제 사용자의 후기 텍스트나 상태 점수를 픽스처로 복사하지 않는다.

### 격리

```java
@Transactional   // 통합 테스트는 롤백
```

배치 테스트처럼 트랜잭션 밖 동작을 검증할 때는 `@Sql`로 정리한다.

---

## 6. 아키텍처 테스트

ArchUnit으로 규칙을 강제한다.

```java
@Test
void 컨트롤러는_매퍼를_직접_호출하지_않는다() {
    noClasses().that().resideInAPackage("..controller..")
        .should().dependOnClassesThat().resideInAPackage("..mapper..")
        .check(classes);
}

@Test
void 도메인간_매퍼_직접참조_금지() {
    // trip 도메인이 report 도메인의 Mapper를 직접 부르지 않는다
}

@Test
void 사진_업로드_엔드포인트가_없다() {
    noMethods().that().areAnnotatedWith(PostMapping.class)
        .should().haveRawParameterTypes(MultipartFile.class)
        .check(classes);
}
```

마지막 테스트는 "사진을 서버에 저장하지 않는다"는 원칙을 코드로 고정한다. 사람이 잊어도 빌드가 막는다.

---

## 7. 실행

```bash
./gradlew test                        # 전체
./gradlew test --tests "*Survey*"     # 필터
./gradlew jacocoTestReport            # 커버리지 리포트
```

Docker가 실행 중이어야 한다 (Testcontainers).

---

## 8. 커버리지 기준

```
도메인 계산 로직    80% 이상 — 필수
Service            60% 이상
Controller         강제하지 않음
전체               측정하되 게이트로 쓰지 않음
```

**전체 커버리지 숫자를 목표로 삼지 않는다.** 계산 로직 80%가 전체 70%보다 안전하다. 숫자를 맞추려고 Getter 테스트를 쓰지 않는다.

---

## 9. 테스트 명명

한국어로 무엇을 검증하는지 쓴다.

```java
@Test
void 변화량은_음수를_허용한다() { }

@Test
void 필수동의_누락시_가입이_거부된다() { }

@Test
void 무효토큰_재사용시_전체토큰이_폐기된다() { }
```

`test1`, `shouldWork` 같은 이름을 쓰지 않는다. 테스트 이름이 곧 명세다.
