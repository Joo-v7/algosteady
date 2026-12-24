package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.io.Resource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 콘텐츠 기준 코드의 언어별 실제 실행 검증
 *
 * @author Joo
 * @since 2026.10
 */
class ExerciseContentDockerTests extends DockerExecutionFixture {

    @ParameterizedTest
    @MethodSource("com.algosteady.support.ExerciseContentSource#languageContents")
    @DisplayName("과제 기준 코드의 전체 테스트를 실제 실행으로 검증합니다.")
    void execute_success_withContentReference(Resource contentResource, String languageId) throws Exception {
        // given
        JsonNode metadata = JsonMapper.builder().build().readTree(contentResource.getContentAsString(StandardCharsets.UTF_8));
        JsonNode language = metadata.path("languages").path(languageId);
        JsonNode tests = JsonMapper.builder().build().readTree(contentResource.createRelative(language.path("tests").asString()).getContentAsString(StandardCharsets.UTF_8));
        List<TestInput> inputs = new ArrayList<>();
        tests.forEach(test -> inputs.add(new TestInput(test.path("id").asString(), test.path("input").asString())));
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.fromId(languageId),
                contentResource.createRelative(language.path("reference").asString()).getContentAsString(StandardCharsets.UTF_8),
                contentResource.createRelative(language.path("harness").asString()).getContentAsString(StandardCharsets.UTF_8), inputs);

        List<TestExecutionResult> delivered = new ArrayList<>();

        // when
        ExecutionResult result = codeExecutionService.execute(request, delivered::add);

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        Assertions.assertEquals(tests.size(), result.tests().size());
        Assertions.assertEquals(result.tests(), delivered);
        for (int index = 0; index < tests.size(); index++) {
            JsonNode expected = tests.get(index).path("expected");
            TestExecutionResult actual = result.tests().get(index);
            Assertions.assertEquals(inputs.get(index).id(), actual.testId());
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status(), actual.toString());
            Assertions.assertEquals(expected.path("stdout").asString(), actual.stdout(), actual.testId());
            Assertions.assertEquals(expected.path("exitCode").asInt(), actual.exitCode(), actual.testId());
            Assertions.assertEquals(expected.path("stderrRequired").asBoolean(), !actual.stderr().isBlank(), actual.testId());
            Assertions.assertNotNull(actual.executionTimeNanos());
            Assertions.assertTrue(actual.executionTimeNanos() >= 0);
        }
    }
}
