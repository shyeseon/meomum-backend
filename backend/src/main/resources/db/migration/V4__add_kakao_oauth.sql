-- 카카오 로그인 지원.
-- 소셜 전용 계정은 비밀번호가 없을 수 있어 password_hash를 nullable로 바꾸고,
-- 제공자(provider) + 제공자 쪽 고유 id로 사용자를 찾을 수 있게 컬럼을 추가한다.

ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL,
    ALTER COLUMN password_algo DROP NOT NULL,
    ADD COLUMN oauth_provider varchar(20),
    ADD COLUMN oauth_id       varchar(100);

ALTER TABLE users
    ADD CONSTRAINT ck_users_oauth_provider CHECK (oauth_provider IS NULL OR oauth_provider IN ('KAKAO'));

-- 같은 카카오 계정으로 중복 가입되지 않도록. deleted_at IS NULL 조건은 email 유니크 인덱스와 동일한 정책.
CREATE UNIQUE INDEX ux_users_oauth ON users (oauth_provider, oauth_id)
    WHERE oauth_provider IS NOT NULL AND deleted_at IS NULL;

COMMENT ON COLUMN users.oauth_provider IS '소셜 로그인 제공자. NULL이면 이메일/비밀번호 계정';
COMMENT ON COLUMN users.oauth_id IS '제공자 쪽 고유 사용자 ID (카카오는 숫자 id를 문자열로 저장)';
