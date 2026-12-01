package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Python 힙·체이닝·경로 압축·부분 정렬 오답 검증
 *
 * @author Joo
 * @since 2026.11
 */
@EnabledIfSystemProperty(named = "algosteady.docker.tests", matches = "true")
class PythonStructureContentDockerTests {

    private final DockerExecutionFixture fixture = new DockerExecutionFixture();

    @ParameterizedTest
    @ValueSource(strings = {"heap-child", "hash-copy", "set-compression", "sort-range"})
    @DisplayName("구조·참조·경로 압축·정렬 범위를 어기는 구현을 거부합니다.")
    void execute_fail_withBrokenContract(String scenario) throws Exception {
        // given
        String exerciseId = switch (scenario) {
            case "heap-child" -> "heap-max";
            case "hash-copy" -> "hash-chaining";
            case "set-compression" -> "set-union-find";
            case "sort-range" -> "sort-quick";
            default -> throw new IllegalArgumentException(scenario);
        };
        Path directory = Path.of("../content", exerciseId, "python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String mistake = switch (scenario) {
            case "heap-child" -> reference.replace("            child += 1", "            pass");
            case "hash-copy" -> reference.replace("            return node", "            return ListNode(Element(node.item.key))");
            case "set-compression" -> reference.replace("    parent[curr] = set_find(parent[curr])\n    return parent[curr]", "    return set_find(parent[curr])");
            case "sort-range" -> reference.substring(0, reference.indexOf("def quick_sort(")) + "def quick_sort(values, left, right):\n    values.sort()\n";
            default -> throw new IllegalArgumentException(scenario);
        };
        String input = switch (scenario) {
            case "heap-child" -> "INIT 0\nPUSH 0 20\nPUSH 0 10\nPUSH 0 15\nPUSH 0 5\nPOP 0\n";
            case "hash-copy" -> "ADD 0 1\nSEARCH 0 1\n";
            case "set-compression" -> "INIT 5\nUNION 0 1\nUNION 1 2\nUNION 2 3\nFIND 0\nSTATE\n";
            case "sort-range" -> "LOAD 5 9 4 3 2 8\nSORT 1 3\n";
            default -> throw new IllegalArgumentException(scenario);
        };
        String error = switch (scenario) {
            case "heap-child" -> "힙 순서 오류";
            case "hash-copy" -> "검색 반환 참조 또는 원본 보존 오류";
            case "set-compression" -> "부모 연결·전체 경로 압축·다른 경로 보존 오류";
            case "sort-range" -> "정렬";
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, mistake, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput(scenario, input)));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, result.tests().getFirst().status());
        Assertions.assertNotEquals(0, result.tests().getFirst().exitCode());
        Assertions.assertTrue(result.tests().getFirst().stderr().contains(error), result.tests().getFirst().toString());
    }

    @AfterEach
    void verify_cleanedUp() throws Exception {
        fixture.assertCleanedUp();
    }
}
