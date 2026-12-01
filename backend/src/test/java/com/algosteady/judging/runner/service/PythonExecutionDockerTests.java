package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Python 문법 검사·실행 제한과 테스트별 프로세스 격리 검증
 *
 * @author Joo
 * @since 2026.11
 */
@EnabledIfSystemProperty(named = "algosteady.docker.tests", matches = "true")
class PythonExecutionDockerTests {

    private final DockerExecutionFixture fixture = new DockerExecutionFixture();
    private final String harness = "import runpy\nrunpy.run_path('/input/submission.py', run_name='__main__')\n";

    @Test
    @DisplayName("문법 오류가 있으면 테스트를 실행하지 않습니다.")
    void execute_fail_withSyntaxError() throws Exception {
        // given
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, "def broken(:\n", harness, List.of(new TestInput("syntax", "")));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.FAILED, result.preparation().status());
        Assertions.assertTrue(result.preparation().stderr().contains("SyntaxError"));
        Assertions.assertEquals(TestExecutionResult.Status.NOT_EXECUTED, result.tests().getFirst().status());
    }

    @Test
    @DisplayName("예외와 시간 초과 이후에도 새 프로세스에서 다음 테스트를 실행합니다.")
    void execute_success_withIndependentProcesses() throws Exception {
        // given
        String code = """
                import sys
                value = sys.stdin.read().strip()
                if value == 'error':
                    raise ValueError('invalid')
                if value == 'loop':
                    while True:
                        pass
                print('정상')
                """;
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, code, harness,
                List.of(new TestInput("exception", "error"), new TestInput("timeout", "loop"), new TestInput("next", "ok")));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        Assertions.assertEquals(1, result.tests().getFirst().exitCode());
        Assertions.assertTrue(result.tests().getFirst().stderr().contains("ValueError"));
        Assertions.assertEquals(TestExecutionResult.Status.TIME_LIMIT_EXCEEDED, result.tests().get(1).status());
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, result.tests().getLast().status());
        Assertions.assertEquals("정상\n", result.tests().getLast().stdout());
        Assertions.assertEquals(0, result.tests().getLast().exitCode());
    }

    @AfterEach
    void verify_cleanedUp() throws Exception {
        fixture.assertCleanedUp();
    }
}
