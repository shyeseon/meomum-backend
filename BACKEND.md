# 백엔드 기능·도메인 명세

> 이 문서는 **무엇을 만드는가**를 다룬다.
> 어떻게 만드는가는 `docs/`의 개별 문서에 있다.

| 이 문서에 없는 것 | 위치 |
|---|---|
| 아키텍처·패키지 구조 | `docs/ARCHITECTURE.md` |
| 테이블·FK 정책 | `docs/DATABASE.md` |
| API 응답·오류 규칙 | `docs/API_CONVENTIONS.md` |
| 설문 문항·계산식 | `docs/SURVEY_RULES.md` |
| 인증·동의·개인정보 | `docs/SECURITY.md` |

---

## 1. 서비스 개요

여행 전후의 몸과 마음 상태를 기록해 회복의 변화를 보여준다.

```
웰니스 상태 체크 → 맞춤 코스 추천 → 여행 중 측정 → 회복 리포트 → 누적
```

### 제품 원칙

| 원칙 | 구현상 의미 |
|---|---|
| 기록은 기본 비공개 | 공개는 SHARE 동의가 유효할 때만 |
| 사진은 기기에만 | 서버는 참조 키만 보관, 외부 전송 금지 |
| 스냅샷 불변성 | 원본 변경·삭제와 무관하게 기록 보존 |
| 숫자는 코드, 문장은 AI | 점수·집계는 서버, AI는 문장화만 |
| 원본 보존 | API 원문·설문 원응답 보존 → 로직 변경 시 재계산 |
| 버전 명시 | 설문·채점 규칙에 버전 부여, 응답에 스냅샷 |

---

## 2. 도메인 구성

```
account    사용자 · 인증 · 동의 · 탈퇴
wellness   유형 체크 · 일별 컨디션
catalog    시설 · 프로그램 · 테마 (외부 수집)
trip       여행 · 일정 타임라인 · 북마크
record     코스/여행 전후 기록 · 셋로그
survey     설문 정의 · 회복 경험 설문
report     리포트 생성 작업 · 리포트
feed       공개 회복 기록 · 신고
notify     알림
batch      TourAPI 동기화 · 파싱 · 스케줄러
```

---

## 3. 핵심 기능

### 3.1 웰니스 유형 체크

8문항 선택형으로 사용자의 회복 선호 성향을 4유형으로 분류한다.

```
FOREST   숲 — 조용한 자연
WATER    물 — 온천·해양·스파
INNER    내면 — 명상·한방
ACTIVITY 활동 — 트레킹·요가
```

- 가중치는 클라이언트에 내려보내지 않는다. 채점은 서버에서만
- 재검사 가능. 이력을 보존하고 `is_current`로 최신 판별
- 결과 응답에 "의료적·심리학적 진단이 아님" 고지 포함

> 문항·채점식은 `docs/SURVEY_RULES.md`

### 3.2 시설·프로그램 탐색

한국관광공사 웰니스 관광 데이터 174개소를 배치로 수집한다.

**노출 조건**

| 대상 | 조건 |
|---|---|
| 시설 목록 | `is_active AND is_type_confirmed` |
| 코스 담기 가능 프로그램 | `is_active AND source_kind IN ('VERIFIED','MANUAL')` |
| 자동 파싱 프로그램(`PARSED`) | 상세의 "체험 안내" 텍스트로만 표시 |

**시설과 프로그램의 관계** — API는 시설 단위로만 데이터를 준다. 프로그램은 시설의 `expguide`(체험 안내 자유 텍스트)를 파싱해 만든다. 측정이 붙는 단위가 프로그램이므로 이 분리가 필요하다.

시설 자체가 하나의 프로그램인 경우(예: 단일 테라피 업체)에는 시설명으로 프로그램 1건을 만든다.

### 3.3 일정 만들기

**두 가지 진입점이 있다.**

```
자동 — 시설 상세에서 "이 프로그램으로 일정 짜주기"
       POST /trips/from-program/{programId}
       → 템플릿 기반으로 코스가 채워진 상태로 생성

직접 — MY에서 "새 일정 만들기"
       POST /trips
       → 빈 상태에서 사용자가 코스를 담음
```

**일정은 단일 타임라인이다.** 웰니스 코스와 식당·관광지가 `trip_itinerary_items` 한 테이블에 `item_type`으로 구분돼 들어간다.

```
PROGRAM      웰니스 프로그램 — 전/후 측정 대상
RESTAURANT   음식점
TOUR_SPOT    관광지
STAY         숙박
TRANSPORT    이동
CUSTOM       직접 입력
```

**주변 장소는 기본 공백이다.** 사용자가 "이 시간 채우기"를 누를 때만 주변 검색을 호출한다. 시설 상세에서 자동으로 노출하지 않는다. 앱이 채우는 것은 웰니스 코스까지이고, 나머지는 사용자 선택이다.

**상태 전이**

```
DRAFT ──[일정 확정]──> PLANNED ──[여행 시작]──> ONGOING
                                                  │
                                    [종료일 경과] ↓
                                              COMPLETED
       어느 단계에서든 ──> CANCELLED
```

`REPORTED`는 여행 상태가 아니다. 리포트 생성 결과는 `report_generation_jobs.status`로 별도 관리한다. 여행은 끝났는데 AI 생성이 실패한 상황을 여행 상태로는 표현할 수 없기 때문이다.

### 3.4 기록

세 층위의 기록이 있다.

| 층위 | 테이블 | 시점 |
|---|---|---|
| 일별 컨디션 | `daily_wellness` | 하루 1회 |
| 코스 전후 | `course_records` | 코스마다 전/후 |
| 여행 전후 | `trip_records` | 여행마다 전/후 |
| 순간 기록 | `setlogs` | 자유 |

**사진 처리**

```
기기: 사진 촬영 → 로컬 저장 → UUID 발급
서버: UUID(photo_local_key) + device_id 만 수신
      record_local_assets 에 등록
```

다른 기기에서 접근하면 깨진 이미지 대신 "이 사진은 다른 기기에 저장돼 있어요" 안내를 표시할 수 있다.

가입·기록 화면에 다음을 명시한다.

```
기록 사진은 서버에 백업되지 않습니다.
앱을 삭제하거나 기기를 변경하면 사진은 복구되지 않습니다.
```

### 3.5 회복 경험 설문

여행 전과 후의 문항이 다르므로 별도로 받는다.

```
여행 전  기대 회복    4문항   여행 시작 D-1
여행 후  몰입 회복    3문항   귀가 다음날
        교류 회복    3문항
        회상 회복    3문항
```

**전후 차이값을 계산하지 않는다.** 질문 자체가 다르므로 "여행 후 − 여행 전"은 의미가 없다. 네 차원을 병렬로 표시한다.

> 문항 전문·환산식은 `docs/SURVEY_RULES.md`

### 3.6 회복 리포트

**생성은 비동기다.**

```
POST /trips/{id}/reports  → 202 Accepted (jobId)
GET  /trips/{id}/reports  → 상태 + 결과
```

LLM 호출은 지연·타임아웃·사용량 제한이 정상 범주에서 발생한다. HTTP 요청 안에서 기다리면 게이트웨이 타임아웃과 중복 요청으로 이어진다.

**역할 분리**

```
서버 → computed_json  모든 수치 계산 완료
LLM  → report_json    headline / bestMoment / typeInsight /
                      healingSummary / nextSuggestion
```

**안전장치**

| 상황 | 처리 |
|---|---|
| LLM 응답에 없는 숫자 등장 | 폴백 |
| 3회 재시도 실패 | `FALLBACK` — 규칙 기반 템플릿 |
| 설문 미응답 등 데이터 누락 | `PARTIAL` — 해당 카드 생략 |
| 재조회 | 저장본만 반환 (재생성하지 않음) |

**프롬프트 제약**

```
- 의료적 진단·치료·처방을 암시하지 않는다
- 제공된 숫자 외의 수치를 만들어내지 않는다
- 기대 회복과 여행 후 회복을 뺄셈으로 비교하지 않는다
- 점수가 낮아져도 사용자를 탓하지 않는다
  (X) "회복이 충분하지 않았네요"
  (O) "이번엔 몸이 더 쉬어야 했나 봐요"
```

### 3.7 회복 기록 피드

사진 없이 **회복 수치가 주인공인 피드**다.

```
노출: 유형 스냅샷 · 4축 변화량 · 후기 텍스트 · 방문 월(YYYY-MM)
비노출: 사진 · 실명·닉네임 · 일 단위 날짜 · user_id
```

이름 대신 웰니스 유형("숲에 머무는 사람")으로 표시해 익명성을 지키면서도 "나와 같은 유형" 필터가 동작하게 한다.

**공개 조건** — `SHARE` 동의가 유효할 때만. 동의를 철회하면 `HIDDEN_BY_CONSENT`로 일괄 전환된다.

**재동의해도 자동 복구하지 않는다.** 과거 게시물이 사용자 의사와 무관하게 다시 공개되는 것은 프라이버시 사고다. 명시적으로 다시 묻는다.

> 상세는 `docs/SECURITY.md`

---

## 4. 배치

### 4.1 TourAPI 동기화

```
① LIST          목록 → facilities UPSERT (content_id 기준)
② DETAIL_INTRO  운영정보·expguide → facilities 갱신
③ DETAIL_COMMON overview → facilities 갱신
④ PARSE_PROGRAM expguide 파싱 → programs UPSERT (source_key 기준)
```

**큐레이션 컬럼을 건드리면 안 된다.** 배치는 API 미러 컬럼만 갱신한다.

```
갱신 대상    facility_name, base_addr, tel, overview, use_time, ...
갱신 금지    wellness_type, is_type_confirmed, is_gov_certified,
            is_curated, tags
```

수작업으로 지정한 유형·인증·검수 결과가 배치 한 번에 날아가면 복구할 수 없다.

### 4.2 프로그램 파싱

**DELETE 후 재삽입하지 않는다.** `program_id`가 매번 바뀌면 북마크·일정 참조·검수 이력이 끊어진다.

```
source_key = sha256(facility_id + "|" + normalized_name)

기존 항목 → UPSERT (ON CONFLICT source_key)
신규 항목 → INSERT
미발견 항목 → is_active = false (물리 삭제 금지)
```

**파싱 규칙**

```
1. HTML 제거는 정규식이 아니라 파서(Jsoup)
2. 구분자 우선순위: "/" → 줄바꿈·"·" → "," 
3. 괄호 안에 콤마가 있으면 괄호 안이 실제 목록
4. 노이즈 제거: 운영, 가능, 문의, 예약, 상시, 프로그램
5. 길이 2~50자만 채택
```

**신뢰도 판정** — 운영시간·가격·요일 패턴이 섞이면 프로그램명이 아닐 가능성이 높다.

```
시간 패턴(00:00)   → 0.3
가격 패턴(0,000원) → 0.3
요일 패턴          → 0.4
30자 초과          → 0.5
그 외              → 0.9
```

`parse_confidence < 0.7`은 검수 큐로 보내고 `VERIFIED` 전까지 코스 담기에 노출하지 않는다.

**예약 여부 판별** — `rest_date`와 `overview`를 **모두** 스캔한다. "100% 사전 예약제" 문구가 `overview`에만 있는 사례가 실재한다.

### 4.3 알림 스케줄러

| 시점 | 유형 |
|---|---|
| 여행 시작 D-1 | `TRIP_PRE_SURVEY` |
| 코스 시작 시각 | `COURSE_LOG` |
| 종료일 당일 저녁 | `TRIP_POST_SURVEY` |
| 귀가 다음날 오전 | `HEALING_SURVEY` |
| 리포트 생성 완료 | `REPORT_READY` |

**멀티 인스턴스 대응이 필수다.** 스케줄러가 여러 서버에서 돌면 같은 알림이 중복 발송된다. `FOR UPDATE SKIP LOCKED` + ShedLock을 함께 쓴다.

**일정 변경 시 재생성** — 여행 날짜가 바뀌거나 취소되면 기존 예약 알림을 `CANCELLED` 처리하고 다시 만든다.

```
idempotency_key = {tripId}:{notiType}:{scheduledDate}
```

### 4.4 리포트 생성 워커

```
PENDING 조회 (FOR UPDATE SKIP LOCKED)
  → GENERATING 전환 + locked_by 기록
  → computed_json 계산 (서버)
  → LLM 호출
  → 숫자 검증
  → SUCCEEDED / PARTIAL / FALLBACK
실패 시 attempt_count++, 지수 백오프
3회 실패 → FALLBACK 템플릿
```

### 4.5 탈퇴 파기

`users`에 CASCADE가 없으므로 명시적으로 수행한다.

```
PENDING → DB_PURGED → STORAGE_PURGED → CACHE_PURGED → COMPLETED
```

| 단계 | 대상 |
|---|---|
| DB_PURGED | 자식 테이블 → trips 하위 → users 순 |
| STORAGE_PURGED | 프로필 이미지 오브젝트 |
| CACHE_PURGED | 세션 캐시, 푸시 토큰, refresh_tokens |

대량 데이터는 배치 단위로 나눠 삭제한다. 한 트랜잭션에서 지우면 긴 락이 걸린다.

---

## 5. 미해결 사항

| 항목 | 내용 |
|---|---|
| 테마코드 분포 | 174건의 `wellnessThemaCd` 실제 종류 확인. 탐색 카테고리 확정의 전제 |
| 유형 큐레이션 | 시설별 `wellness_type` 지정은 수작업. 키워드 초안 후 검수 |
| 우수웰니스관광지 | API에 플래그 없음. 문체부 명단 수작업 대조 |
| 위치정보 저장 여부 | 좌표를 요청 처리에만 쓰고 폐기할지 확정 (동의 범위에 영향) |
| Boot 4.1 스타터 검증 | MyBatis·Springdoc 스켈레톤 확인 (착수 첫날) |
