# 인증 · 개인정보 · 보안

---

## 1. 이 서비스가 다루는 데이터의 성격

```
몸 상태 점수 · 마음 상태 점수 · 스트레스 관련 지표
감정 태그 · 웰니스 유형 · 회복 경험 설문 · 여행 전후 변화
```

개인정보 보호법은 **건강에 관한 정보를 민감정보로 규정**하고 일반 개인정보와 **분리된 별도 동의**를 요구한다. 자기보고 기반이라 의료 데이터가 아니라는 해석도 가능하지만, 판단이 갈리는 영역에서 보수적으로 처리한다.

동의 항목 하나 추가하는 비용은 거의 없고, 누락 시 리스크는 서비스 중단 수준이다.

---

## 2. 동의 관리

### 동의 유형

| 유형 | 필수 | 대상 데이터 |
|---|---|---|
| `TERMS` | ✓ | — |
| `PRIVACY` | ✓ | 계정 정보 |
| `SENSITIVE_HEALTH` | ✓ | 몸·마음 상태 점수, 감정 태그, 유형, 회복 설문 |
| `AI_PROCESSING` | ✓ | 리포트 생성 위탁 |
| `LOCATION` | | 주변 검색 시 사용자 좌표 |
| `SHARE` | | 회복 기록 익명 공개 |
| `MARKETING` | | 알림 |

**필수 4종 중 하나라도 없으면 가입을 거부한다.**

### 저장

```
user_consents
- consent_type
- policy_version       "2026-07-01"
- policy_hash          약관 원문 해시
- is_agreed
- collection_channel   SIGNUP / SETTINGS / REPORT_FLOW / SHARE_FLOW
- agreed_at
- withdrawn_at         NULL = 유효

policy_versions
- consent_type, version
- title, content       약관 원문
- content_hash
- effective_from / effective_to
```

**원문을 보관하는 이유** — 문자열 버전만 저장하면 분쟁 시 사용자가 실제로 어떤 문구에 동의했는지 입증할 수 없다.

### 철회

```
withdrawn_at 세팅 → 해당 동의 무효
SHARE 철회 시 → shared_records.status = 'HIDDEN_BY_CONSENT' 일괄 전환
```

---

## 3. 인증

### 토큰

```
Access Token    JWT, 30분
Refresh Token   서버 저장, 14일
```

### Refresh Token 정책

```
저장        SHA-256 해시만 저장. 원문 저장 금지
재발급      Rotation — 새 토큰 발급 시 기존 토큰 즉시 무효화
재사용 감지  무효화된 토큰이 다시 오면 해당 사용자 전 토큰 폐기
폐기        로그아웃(해당 세션) / 비밀번호 변경(전체) / 탈퇴(전체)
```

**재사용 감지가 핵심 방어선이다.** 토큰이 탈취돼 공격자가 먼저 갱신하면, 정상 사용자의 다음 요청이 무효 토큰으로 들어온다. 이때 전체를 폐기해 공격자도 함께 끊는다.

```java
if (token.revokedAt() != null) {
    refreshTokenService.revokeAll(token.userId(), REUSE_DETECTED);
    throw new TokenReuseDetectedException();
}
```

```
refresh_tokens.revoke_reason
LOGOUT · ROTATED · REUSE_DETECTED · PASSWORD_CHANGED · WITHDRAWN · EXPIRED
```

### 비밀번호

```
기본     Argon2id  (users.password_algo = 'ARGON2ID')
대안     bcrypt work factor 12+ (인스턴스 메모리 제약 시)
```

OWASP는 신규 시스템에 Argon2id를 우선 권고한다. Spring Security에 `Argon2PasswordEncoder`가 포함돼 있다. bcrypt로 후퇴한다면 사유를 기록한다.

**정책**

```
최소 8자, 영문+숫자 조합
최대 72바이트 (bcrypt 사용 시 입력 길이 제한)
직전 비밀번호 재사용 금지
```

### 이메일 유일성

```sql
CREATE UNIQUE INDEX ux_users_email_active
    ON users (lower(email)) WHERE deleted_at IS NULL;
```

탈퇴 계정은 인덱스에서 제외되므로 **원본 이메일이 보존된다.** `#DELETED#` 접미사를 붙여 이메일을 훼손하는 방식을 쓰지 않는다.

대소문자만 다른 중복 가입도 `lower()`로 막힌다.

---

## 4. 사진 정책

### 원칙

```
기록 사진    사용자 기기에만 저장. 서버는 참조 키만 보관
프로필 사진  오브젝트 스토리지 (object_key 저장, URL 아님)
외부 전송    금지 — LLM API에 이미지를 넘기지 않는다
```

### 서버가 받는 것

```json
{
  "photoLocalKey": "550e8400-e29b-41d4-a716-446655440000",
  "deviceId": "device-abc"
}
```

```
record_local_assets
- user_id, device_id
- domain_type   COURSE_RECORD / TRIP_RECORD / SETLOG / TRIP_COVER
- domain_id
- local_key
- status        ACTIVE / MISSING / DELETED
```

**등록부를 두는 이유** — 다른 기기에서 접근했을 때 깨진 이미지 대신 "이 사진은 다른 기기에 저장돼 있어요"를 표시할 수 있다.

### 사용자 고지

가입 화면과 기록 화면에 명시한다.

```
기록 사진은 서버에 백업되지 않습니다.
앱을 삭제하거나 기기를 변경하면 사진은 복구되지 않습니다.
```

프라이버시 정책의 비용을 사용자가 알고 선택하게 한다.

### 프로필 사진에 object_key를 쓰는 이유

URL을 저장하면 CDN 도메인이나 서명 방식이 바뀔 때 전 레코드를 수정해야 한다. 키만 저장하고 조회 시점에 URL을 조립한다.

---

## 5. 공개 기록 (피드)

### 노출 항목

```
노출     유형 스냅샷 · 4축 변화량 · 후기 텍스트 · 방문 월(YYYY-MM)
비노출   사진 · 실명·닉네임 · 일 단위 날짜 · user_id
```

일 단위 날짜를 빼는 이유는 다른 정보와 조합하면 개인 식별 위험이 있기 때문이다.

### 조회 조건

```sql
SELECT sr.* FROM shared_records sr
  JOIN user_consents uc ON uc.user_id = sr.user_id
   AND uc.consent_type = 'SHARE'
   AND uc.is_agreed
   AND uc.withdrawn_at IS NULL
 WHERE sr.status = 'PUBLIC'
   AND sr.pii_check_status = 'PASSED';
```

### 상태 분리

```
PUBLIC              공개 중
HIDDEN_BY_USER      사용자가 개별 숨김
HIDDEN_BY_CONSENT   동의 철회로 숨김
HIDDEN_BY_ADMIN     신고·검수로 차단
```

**재동의해도 자동 복구하지 않는다.** 동의 상태와 게시 상태를 하나로 관리하면, 사용자가 철회했다가 다시 동의할 때 과거 게시물이 전부 되살아난다. 사용자가 의도하지 않은 재공개는 프라이버시 사고다.

재동의 시 "이전에 공개했던 기록을 다시 공개할까요?"를 명시적으로 묻는다.

### 후기 텍스트 검사

자유 입력이므로 개인정보가 섞일 수 있다. 응답 필드를 제외하는 것만으로는 부족하다.

```java
PHONE = "01[0-9]-?\\d{3,4}-?\\d{4}"
EMAIL = "[\\w.]+@[\\w.]+\\.\\w+"
RRN   = "\\d{6}-?[1-4]\\d{6}"
```

```
작성 중   패턴 검출 시 경고 표시
저장 시   검출되면 pii_check_status = 'FLAGGED' → 피드 미노출
```

신고 기능(`shared_record_reports`)과 관리자 숨김을 함께 운영한다.

---

## 6. 위치정보

`/places/nearby`에 사용자 좌표를 넘기려면 `LOCATION` 동의가 필요하다.

```
동의 있음   사용자 좌표 기준 검색
동의 없음   시설 좌표 기준 검색 (기능은 동작함)
저장        하지 않음 — 요청 처리에만 사용
```

위치정보법은 개인위치정보 이용 시 사전 동의와 최소 수집을 요구한다. 좌표를 저장하지 않으면 동의 범위가 좁아진다.

---

## 7. 탈퇴와 파기

```
탈퇴 요청 → users.deleted_at 세팅 (논리 삭제)
          → account_deletion_jobs 생성 (scheduled_at = now + 30일)
          → 유예기간 경과 후 배치 실행
```

### 파기 단계

```
PENDING → DB_PURGED → STORAGE_PURGED → CACHE_PURGED → COMPLETED
```

| 단계 | 대상 |
|---|---|
| DB_PURGED | 자식 테이블 → trips 하위 → users 순 삭제 |
| STORAGE_PURGED | 프로필 이미지 오브젝트 |
| CACHE_PURGED | 세션 캐시, 푸시 토큰, refresh_tokens |

**`users`에 CASCADE를 걸지 않는 이유** — DB 밖 데이터(오브젝트 스토리지, 캐시)가 남고, 어디까지 지워졌는지 감사할 수 없다. 단계별로 기록한다.

대량 데이터는 배치 단위로 나눠 삭제한다. 한 트랜잭션에서 지우면 긴 락과 큰 트랜잭션이 발생한다.

---

## 8. 로깅

```
금지   이메일, 닉네임, 상태 점수, 감정 태그, 후기 텍스트, 좌표
사용   user_id (ULID)
```

```java
// 나쁨
log.info("기록 저장: user={}, mentalCalm={}", email, score);

// 좋음
log.info("기록 저장: userId={}, itemId={}", userId, itemId);
```

에러 응답에 스택트레이스나 SQL을 노출하지 않는다.

---

## 9. 시크릿 관리

```
환경변수     TOUR_API_KEY, LLM_API_KEY, JWT_SECRET, DB 접속정보
금지        코드·설정 파일에 하드코딩, 저장소 커밋
클라이언트   LLM API 키를 절대 내려보내지 않는다 (서버 경유 호출)
```

설문 가중치(`options_json`)도 클라이언트에 내려보내지 않는다. 채점을 클라이언트에서 하면 조작 가능하다.

---

## 10. 권한 검사

모든 사용자 리소스 접근에 소유권을 확인한다.

```java
// 남의 여행에 접근하는 것을 막는다
Trip trip = tripMapper.findById(tripId);
if (!trip.userId().equals(currentUserId)) {
    throw new ForbiddenException();   // 403
}
```

**404가 아니라 403을 반환할지 판단한다.** 존재 여부 자체가 정보가 되는 경우(다른 사용자의 리소스 ID 탐색)에는 404로 통일하는 것이 안전하다. 이 서비스에서는 ULID를 쓰므로 ID 추측이 어려워 403으로 명확히 알린다.
