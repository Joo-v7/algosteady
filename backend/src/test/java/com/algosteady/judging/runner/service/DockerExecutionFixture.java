package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.config.RunnerProperties;
import com.algosteady.judging.runner.infrastructure.DockerContainerManager;
import com.algosteady.judging.runner.infrastructure.ProcessExecutor;
import org.junit.jupiter.api.AfterEach;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Docker 테스트의 공통 실행 환경과 자원 정리 확인
 *
 * @author Joo
 * @since 2026.10
 */
public abstract class DockerExecutionFixture {

    final RunnerProperties runnerProperties = new RunnerProperties(Map.of("c", "algosteady-runner-c:14.4.0", "python", "algosteady-runner-python:3.14.10"),
            Duration.ofSeconds(30), Duration.ofSeconds(2), Duration.ofSeconds(10), 1048576, 1, "512m", 128, 2, 20, Duration.ofSeconds(5));
    final ProcessExecutor processExecutor = new ProcessExecutor();
    private final ExecutionPool workers = new ExecutionPool(runnerProperties);
    private final DockerContainerManager manager = new DockerContainerManager(processExecutor, runnerProperties);
    protected final CodeExecutionService codeExecutionService = new CodeExecutionService(manager, workers);

    @AfterEach
    protected void assertCleanedUp() throws Exception {
        workers.stop();

        // 다른 테스트나 로컬 서버가 동시에 사용 중인 자원은 검사 대상에서 제외
        String prefix = manager.getResourcePrefix();
        ProcessExecutor.Result containers = processExecutor.execute(List.of("docker", "ps", "-a", "--filter", "name=" + prefix,
                "--format", "{{.Names}}"), null, Duration.ofSeconds(10), 1048576, () -> {});
        assertTrue(containers.succeeded(), containers.diagnostic());
        assertTrue(containers.stdout().isBlank(), containers.stdout());

        try (Stream<Path> files = Files.list(Path.of(System.getProperty("java.io.tmpdir")))) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().startsWith(prefix)), prefix);
        }
    }
}
