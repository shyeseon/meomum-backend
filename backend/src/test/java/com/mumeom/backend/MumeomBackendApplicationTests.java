package com.mumeom.backend;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Testcontainers(PostgreSQL) 없이 컨텍스트 로딩 시 DataSource 연결이 실패하므로 기본 비활성화.
 * docs/TESTING.md 확정 후 Testcontainers 기반 통합 테스트로 대체한다.
 */
@SpringBootTest
class MumeomBackendApplicationTests {

    @Test
    @Disabled("Testcontainers 설정 전까지 비활성화")
    void contextLoads() {
    }
}
