package com.algosteady.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Spring 테스트 컨텍스트마다 독립적인 PostgreSQL 제공
 *
 * @author Joo
 * @since 2026.12
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestConfiguration {

    /**
     * Flyway와 JPA가 함께 사용할 임시 DB 생성
     * @return 개발 환경과 같은 버전의 PostgreSQL 컨테이너
     */
    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18.6-bookworm");
    }
}
