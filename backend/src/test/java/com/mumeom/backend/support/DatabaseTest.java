package com.mumeom.backend.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * docs/TESTING.md 4절 기준 — H2 대신 실제 PostgreSQL로 테스트한다.
 * 부분 인덱스·jsonb·timestamptz에 정합성을 의존하는 코드가 많아 H2로는 검증되지 않는다.
 * 컨테이너가 뜨면 Flyway 마이그레이션이 그대로 적용되므로 스키마 변경도 함께 검증된다.
 *
 * 각 테스트를 트랜잭션으로 감싸고 종료 시 롤백한다 — parsePrograms()처럼 테이블 전체를 훑는 배치가
 * 다른 테스트가 남긴 가데이터까지 집계해버리는 교차 오염을 막는다. 서비스 메서드 자신의 @Transactional은
 * 기본 전파(REQUIRED)로 이 트랜잭션에 합류하므로 동작은 실제와 동일하게 검증된다.
 */
@Testcontainers
@SpringBootTest(classes = TestSupportConfig.class, webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
public abstract class DatabaseTest {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:18-alpine"))
                    .withDatabaseName("mumeom_test")
                    .withUsername("mumeom_test")
                    .withPassword("mumeom_test")
                    .withReuse(true);

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
