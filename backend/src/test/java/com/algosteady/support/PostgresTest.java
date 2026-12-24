package com.algosteady.support;

import com.algosteady.judging.runner.service.CodeExecutionService;
import com.algosteady.judging.runner.service.ExecutionPool;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 공용 풀과 Docker를 격리한 API·DB 통합 테스트
 *
 * @author Joo
 * @since 2026.12
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
@Transactional
@MockitoBean(types = {ExecutionPool.class, CodeExecutionService.class})
public @interface PostgresTest {
}
