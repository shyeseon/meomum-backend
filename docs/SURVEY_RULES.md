# 설문 문항과 계산식

> **모든 계산은 서버에서 수행한다.** 클라이언트와 LLM은 계산하지 않는다.
> 채점 설정은 코드 상수가 아니라 `survey_definitions.scoring_config`(JSONB)에서 읽는다.

---

## 0. 설문 종류

| `survey_kind` | 문항 | 척도 | 시점 |
|---|---|---|---|
| `WELLNESS_TYPE` | 8 | 4지선다 | 최초 1회 (재검사 가능) |
| `COURSE_STATE` | 4 | 0~100 슬라이더 | 코스마다 전/후 |
| `TRIP_STATE` | 4 | 0~100 슬라이더 | 여행 전/후 |
| `TRIP_HEALING` | 4 + 9 | 1~7 Likert | 여행 전 / 여행 후 |

---

## 1. 웰니스 유형 (8문항)

### 결과의 성격 — 반드시 함께 표기

```
본 결과는 의료적·심리학적 진단이 아니다.
Lee & Kim (2023)의 웰니스 관광 동기 요인 구조를 참고하여
서비스 목적에 맞게 재구성한 규칙 기반 선호 프로필이며,
가중치 산출 방식은 서비스 자체 설계다.
```

**원 논문은 동기 6요인과 시장 4세그먼트를 분석한 연구다.** 우리의 4유형(FOREST/WATER/INNER/ACTIVITY)과 직접 대응하지 않으며, 요인 적재량을 개인별 점수 가중치로 쓰는 방식은 논문에서 검증된 것이 아니다.

**문서·화면·발표 자료 어디에서도 "논문이 검증한 유형 분류"로 표현하지 않는다.**

### 유형

```
FOREST    숲에 머무는 사람    조용한 자연에서 회복
WATER     물의 흐름을 따르는 사람  온천·해양·스파
INNER     내면을 살피는 사람   명상·한방·힐링
ACTIVITY  몸을 움직이는 사람   트레킹·요가 등 신체 활동
```

### 문항 구성

```
Q1~Q4  상황 선호   휴식 장소, 스트레스 해소법, 아침 루틴, 여행 목적
Q5~Q8  환경 선호   풍경, 소리, 감촉, 활동 강도
```

각 문항은 4지선다이며 선택지마다 주유형과 부유형에 점수가 배분된다.

### 채점

```java
// scoring_config 예시
{
  "maxScore": { "FOREST": 67.3, "WATER": 59.8, "INNER": 56.4, "ACTIVITY": 59.2 },
  "subTypeRatio": 0.5,
  "tieBreaker": "ENVIRONMENT_PREFERENCE"   // Q5~Q8 우선
}
```

```java
// 1. 원점수 누적
for (Answer a : answers) {
    Option opt = question.optionOf(a.code());
    raw.add(opt.primaryType(), opt.score());
    raw.add(opt.subType(), opt.score() * config.subTypeRatio());
}

// 2. 정규화 — 유형별 최대 획득 가능 점수가 다르므로 필수
for (Type t : Type.values()) {
    normalized.put(t, raw.get(t) / config.maxScore(t) * 100);
}

// 3. 판정
Type result = normalized.entrySet().stream()
    .max(comparingDouble(Map.Entry::getValue))
    .getKey();
```

**정규화가 없으면 특정 유형이 구조적으로 유리해진다.** 유형별 최대 점수가 67.3 대 56.4로 다르기 때문이다.

**동점 처리** — 환경 선호 문항(Q5~Q8) 점수가 높은 유형을 택한다.

### 저장

```
wellness_type_results
- wellness_type          판정 결과
- score_forest/water/inner/activity   정규화 점수 (0~100)
- raw_answers_json       원응답 — 가중치 변경 시 재계산용
- score_details_json     원점수·정규화 과정
- survey_version         문항 버전
- scoring_version        채점 규칙 버전
- is_current             재검사 시 기존 행 false
```

**화면의 `n/8` 분포 바는 정규화 점수와 다른 값이다.** 주유형으로 선택한 횟수를 별도로 센다.

---

## 2. 상태 4축 (코스·여행 전후)

### 문항

동일한 4문항을 전후에 반복 측정한다. 0~100 슬라이더.

| `dimension_code` | 축 | 문항 | 참고 척도 |
|---|---|---|---|
| `BODY_RELAXATION` | 신체 이완 | 지금 몸의 긴장이 얼마나 풀려 있나요? | POMS |
| `MENTAL_CALM` | 마음 평온 | 지금 마음이 얼마나 차분한가요? | STAI-State |
| `VITALITY` | 활력 | 지금 활력과 에너지가 얼마나 느껴지나요? | SVS |
| `RECOVERY_SENSE` | 회복감 | 지금 일상에서 벗어나 재충전된 느낌이 얼마나 드나요? | REQ |

**참고 척도는 근거이지 원본 도구가 아니다.** 각 척도의 다문항 구성을 단일 문항으로 축약한 변형이다.

WHO-5는 "지난 2주" 회고형이라 30분 간격 전후 측정에 부적합해 배제했다.

### 슬라이더 라벨

```
BODY_RELAXATION   매우 피로함 ←→ 완전히 회복됨
MENTAL_CALM       매우 불안함 ←→ 완전히 안정됨
VITALITY          에너지 없음 ←→ 에너지 충만
RECOVERY_SENSE    지침       ←→ 완전히 리프레시
```

### 계산

```java
// 축별 변화량 — 음수 허용
int delta = after.score(axis) - before.score(axis);

// 종합 = 4축 평균
double beforeOverall = avg(before.all4());
double afterOverall  = avg(after.all4());
double overallDelta  = afterOverall - beforeOverall;
```

**음수는 오류가 아니다.** 실제로 체감이 낮아진 것이며 그대로 기록하고 표시한다.

**한쪽이 없으면 계산하지 않는다.**

```java
if (before == null || after == null) {
    return ComparisonResult.incomplete();   // comparison_status = 'INCOMPLETE'
}
```

화면에는 "비교 기록 부족"으로 표시한다. 0으로 채우거나 추정하지 않는다.

### 저장

```
course_records  (itinerary_item_id, record_phase) UNIQUE
trip_records    (trip_id, record_phase) UNIQUE
daily_wellness  (user_id, record_date) UNIQUE

컬럼: score_body_relaxation, score_mental_calm,
      score_vitality, score_recovery_sense
```

---

## 3. 회복 경험 설문

### 근거와 변형

```
Xie et al. (2026), Scientific Reports 16:4193
DOI 10.1038/s41598-025-34286-8
```

원 도구는 **여행 후 13문항 일괄 측정**으로 검증됐다. 우리는 **측정 시점을 여행 전/후로 분리**했으므로 원 논문의 검증 결과를 그대로 물려받지 않는다. 이 점을 문서와 발표 자료에 명시한다.

분리한 이유는 두 가지다. 기대감을 여행 후 회고로 묻는 것보다 여행 전에 실제로 묻는 쪽이 회상 편향이 없고, 화면에 이미 "여행 전 설문 / 여행 후 설문" 구조가 있다.

### 척도

1~7 Likert. 전 문항 공통.

```
1 전혀 그렇지 않다    5 약간 그렇다
2 그렇지 않다        6 그렇다
3 약간 그렇지 않다    7 매우 그렇다
4 보통이다
```

### 여행 전 — 기대 회복 (4문항)

`dimension_code = ANTICIPATION` · 여행 시작 D-1 발송

| 코드 | 문항 |
|---|---|
| `PRE_ANTICIPATION_01` | 여행을 기대하면 미래에 대해 희망차게 느껴진다 |
| `PRE_ANTICIPATION_02` | 다가오는 여행을 생각하면 스트레스가 줄어든다 |
| `PRE_ANTICIPATION_03` | 여행 준비가 정서적 안정감을 준다 |
| `PRE_ANTICIPATION_04` | 여행을 기대하면 일상 기분이 좋아진다 |

### 여행 후 — 3차원 9문항

귀가 다음날 오전 발송

**몰입 회복** `IMMERSION`

| 코드 | 문항 |
|---|---|
| `POST_IMMERSION_01` | 여행지에 몰입하면 몸과 마음이 차분해진다 |
| `POST_IMMERSION_02` | 자연환경이 편안함을 느끼게 해준다 |
| `POST_IMMERSION_03` | 여행 활동이 에너지를 회복시켜준다 |

**교류 회복** `SOCIAL`

| 코드 | 문항 |
|---|---|
| `POST_SOCIAL_01` | 여행 중 사람들과 어울리면 기분이 좋아진다 |
| `POST_SOCIAL_02` | 동행자와 경험을 나누면 유대감이 깊어진다 |
| `POST_SOCIAL_03` | 현지인과의 교류가 소속감을 느끼게 해준다 |

**회상 회복** `REMINISCENCE`

| 코드 | 문항 |
|---|---|
| `POST_REMINISCENCE_01` | 여행을 떠올리면 일상에서 위안이 된다 |
| `POST_REMINISCENCE_02` | 여행 기억이 힘들 때 힘이 된다 |
| `POST_REMINISCENCE_03` | 여행 사진·영상 또는 여행의 기억을 돌아보면 행복해진다 |

> `POST_REMINISCENCE_03`에 "여행의 기억"을 포함한 이유는 사진을 찍지 않은 사용자도 응답할 수 있게 하기 위해서다. 프론트엔드는 기기의 로컬 사진을 설문 화면에 보여줄 수 있지만, **백엔드로는 응답 점수만 전달한다.**

### 계산

```java
// 차원별 원점수 = 문항 평균
double rawMean = answers.stream().mapToInt(Answer::value).average().orElseThrow();

// 0~100 환산
double converted = (rawMean - 1) / 6.0 * 100;

// 여행 후 종합
double postOverall = avg(immersion, social, reminiscence);

// 전체 프로필 — 전후 설문이 모두 제출된 뒤에만 계산
double fullProfile = avg(anticipation, immersion, social, reminiscence);
```

### 전후 차이값을 계산하지 않는다

여행 전과 후의 **문항 자체가 다르다.** 다음 계산은 의미가 없으므로 하지 않는다.

```
(X)  여행 후 점수 − 여행 전 점수
(X)  "기대 79점에서 회상 94점으로 15점 상승"
```

리포트는 네 차원을 병렬로 표시한다.

```
여행 전  기대 회복    79.2
여행 후  몰입 회복    88.9
        교류 회복    66.7
        회상 회복    94.4
```

`full_profile_score`는 "전후 변화량"이 아니라 여행 경험 전체를 요약한 지표다. 이름과 설명에서 변화량으로 오해되지 않게 한다.

### 저장

```
trip_survey_responses  (trip_id, survey_phase) UNIQUE
- anticipation_score / immersion_score / social_score / reminiscence_score
- post_overall_score / full_profile_score
- raw_answers_json     원본 보존
- survey_version, scoring_version

trip_survey_answers    (response_id, question_code) UNIQUE
- question_code, dimension_code, answer_value
```

**JSON과 행을 둘 다 저장한다.** JSON은 원본 보존용, 행은 통계·관리자 조회용이다.

**시점별 점수 컬럼 규칙** — DB CHECK로 강제된다.

```
BEFORE   anticipation_score 있음, 나머지 3개 NULL
AFTER    anticipation_score NULL, 나머지 3개 있음
```

---

## 4. 리포트 집계

```java
// 여행 전후 총점 = 4축 평균
double before = avg(trip.beforeRecord().all4());
double after  = avg(trip.afterRecord().all4());

// trip_records 없으면 코스 기록 평균으로 폴백
if (trip.beforeRecord() == null) {
    before = trip.courseRecords(BEFORE).stream()
                 .mapToDouble(r -> avg(r.all4())).average().orElse(0);
}

// 최고 변화 코스
ItineraryItem best = items.stream()
    .filter(i -> i.itemType() == PROGRAM && i.hasCompleteRecord())
    .max(comparingDouble(Item::deltaAvg))
    .orElse(null);

// 최대 상승 축
Axis largest = Arrays.stream(Axis.values())
    .max(comparingInt(a -> after.score(a) - before.score(a)))
    .orElseThrow();
```

### LLM에 전달하는 것

```json
{
  "courseChanges": {
    "bestCourse": "숲속 호흡 명상",
    "bestCourseDelta": 37.75,
    "largestImprovementAxis": "MENTAL_CALM",
    "axisDeltas": { "bodyRelaxation": 36, "mentalCalm": 47,
                    "vitality": 27, "recoverySense": 41 }
  },
  "tripHealing": {
    "anticipation": 79.17, "immersion": 88.89,
    "social": 66.67, "reminiscence": 94.44, "postOverall": 83.33
  }
}
```

**계산이 끝난 값만 전달한다.** LLM은 이 숫자를 해석해 문장으로 만들 뿐이다.

---

## 5. 버전 관리

문항이나 채점 규칙이 바뀌면 새 버전을 만든다. 기존 행을 수정하지 않는다.

```
survey_definitions
- version           WELLNESS_TYPE_V1 → V2
- scoring_version   V1 → V2
- status            DRAFT → ACTIVE → RETIRED
- effective_from / effective_to
```

응답에는 제출 시점의 버전을 스냅샷으로 남긴다.

```
wellness_type_results.survey_version / scoring_version
trip_survey_responses.survey_version / scoring_version
course_records.survey_version
```

**버전이 없으면 규칙을 바꾼 뒤 과거 결과를 재현할 수 없다.** 채점 설정을 코드 상수로 두면 안 되는 이유도 같다.
