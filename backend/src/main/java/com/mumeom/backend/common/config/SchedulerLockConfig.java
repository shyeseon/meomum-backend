package com.mumeom.backend.common.config;

import javax.sql.DataSource;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ShedLock: 인스턴스를 여러 대 띄워도 같은 이름의 @SchedulerLock 스케줄이 동시에 두 번 실행되지 않게 막는다.
 * 잠금 상태는 DB의 shedlock 테이블(V8 마이그레이션)에 저장한다. 서버가 한 대뿐이어도 무해하게 동작한다.
 */
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "PT2H")
public class SchedulerLockConfig {

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(dataSource);
    }
}
