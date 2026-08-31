package com.mumeom.backend.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.apache.ibatis.session.SqlSessionFactory;
import org.flywaydb.core.Flyway;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

/**
 * DatabaseTest용 최소 컨텍스트.
 *
 * MumeomBackendApplication(@SpringBootAutoConfiguration)을 그대로 재사용하지 않는 이유가 두 가지 있다.
 * 1) @EnableScheduling — ReportGenerationWorker의 @Scheduled가 백그라운드에서 임의로 돌면서
 *    테스트가 직접 호출한 dispatch()와 경합해 재현 불가능한 실패를 만든다.
 * 2) 이 최소 컨텍스트(웹 레이어 없음)에서는 MybatisAutoConfiguration의
 *    @ConditionalOnSingleCandidate(DataSource.class)가 DataSourceAutoConfiguration보다 먼저 평가되어
 *    실패하는 순서 문제가 있다. DataSource/MyBatis/Flyway 빈을 오토컨피규레이션 없이 직접 등록해 우회한다.
 */
@Configuration
// batch/report의 서비스 빈만 스캔한다 — account.controller 등 불필요한 빈까지 끌려오면
// PasswordEncoder처럼 이 최소 컨텍스트에 없는 Security 빈을 요구해 컨텍스트 기동이 실패한다.
// 매퍼는 아래 @MapperScan이 도메인 전체를 별도로 담당하므로 여기 범위와 무관하다.
@ComponentScan(basePackages = {"com.mumeom.backend.domain.batch", "com.mumeom.backend.domain.report"})
@MapperScan("com.mumeom.backend.domain.*.mapper")
public class TestSupportConfig {

    @Bean(destroyMethod = "close")
    public DataSource dataSource(Environment env) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(env.getRequiredProperty("spring.datasource.url"));
        config.setUsername(env.getRequiredProperty("spring.datasource.username"));
        config.setPassword(env.getRequiredProperty("spring.datasource.password"));
        config.setDriverClassName("org.postgresql.Driver");
        DataSource dataSource = new HikariDataSource(config);

        // 실제 앱과 동일하게 Flyway 마이그레이션을 그대로 적용한다 — 스키마 변경도 함께 검증된다.
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(false)
                .load()
                .migrate();
        return dataSource;
    }

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        var factoryBean = new org.mybatis.spring.SqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath:mapper/**/*.xml"));
        var mybatisConfig = new org.apache.ibatis.session.Configuration();
        // application.yml의 mybatis.configuration 설정과 동일하게 맞춘다.
        mybatisConfig.setMapUnderscoreToCamelCase(true);
        mybatisConfig.setCallSettersOnNulls(true);
        factoryBean.setConfiguration(mybatisConfig);
        return factoryBean.getObject();
    }

    @Bean
    public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
        return new SqlSessionTemplate(sqlSessionFactory);
    }

    /** ReportGenerationWorker는 JavaTimeModule이 등록된 ObjectMapper를 Spring 빈으로 주입받는다. */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .setSerializationInclusion(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL);
    }
}
