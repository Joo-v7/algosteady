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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Python 문자열·완전 탐색·DP·포인터 알고리즘의 대표 오답 검증
 *
 * @author Joo
 * @since 2026.11
 */
@EnabledIfSystemProperty(named = "algosteady.docker.tests", matches = "true")
class PythonAlgorithmContentDockerTests {

    private final DockerExecutionFixture fixture = new DockerExecutionFixture();

    @ParameterizedTest
    @ValueSource(strings = {"search-last", "split-empty", "join-mutate", "trie-prefix", "trie-prune", "permutation-restore", "combination-repeat", "subset-restore", "queen-restore", "activity-sort", "memo-store", "memo-reuse", "knapsack-reuse", "lcs-substring", "lcs-range", "pair-reuse", "window-negative"})
    @DisplayName("검색·참조 정리·복구·캐시·점화식·경계의 대표 오답을 구분합니다.")
    void execute_fail_withBrokenAlgorithmContract(String scenario) throws Exception {
        // given
        String exerciseId = switch (scenario) {
            case "search-last" -> "string-brute-force";
            case "split-empty", "join-mutate" -> "string-transform";
            case "trie-prefix", "trie-prune" -> "trie-basic";
            case "permutation-restore" -> "exhaustive-permutations";
            case "combination-repeat" -> "exhaustive-combinations";
            case "subset-restore" -> "exhaustive-subsets";
            case "queen-restore" -> "backtracking-nqueen";
            case "activity-sort" -> "greedy-activity-selection";
            case "memo-store", "memo-reuse" -> "dp-fibonacci";
            case "knapsack-reuse" -> "dp-knapsack";
            case "lcs-substring", "lcs-range" -> "dp-lcs";
            case "pair-reuse" -> "two-pointer-pair";
            case "window-negative" -> "sliding-window-max-sum";
            default -> throw new IllegalArgumentException(scenario);
        };
        Path directory = Path.of("../content", exerciseId, "python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String mistake = switch (scenario) {
            case "search-last" -> reference.replace("range(n - m + 1)", "range(n - m)");
            case "split-empty" -> reference.replace("    return words", "    return text.split(delimiter)");
            case "join-mutate" -> reference.replace("    characters = []", "    words.reverse()\n    characters = []");
            case "trie-prefix" -> reference.replace("return bool(node.is_end)", "return True");
            case "trie-prune" -> reference.replace("node.children[index] = None", "pass");
            case "permutation-restore" -> reference.replace("        used[value] = 0", "        pass");
            case "combination-repeat" -> reference.replace("value + 1, depth + 1", "value, depth + 1");
            case "subset-restore" -> reference.replace("    selected[index] = 0\n", "    selected[index] = 1\n");
            case "queen-restore" -> reference.replace("        columns[row] = -1", "        pass");
            case "activity-sort" -> reference.replace("    activities.sort(key=lambda activity: (activity.end, activity.start, activity.id))", "    pass");
            case "memo-store" -> reference.replace("    memo[n] = previous + before_previous", "    return previous + before_previous");
            case "memo-reuse" -> reference.replace("if memo[n] != -1:", "if n < 2:");
            case "knapsack-reuse" -> reference.replace("table[index - 1][weight - items[index - 1].weight]", "table[index][weight - items[index - 1].weight]");
            case "lcs-substring" -> reference.replace("max(table[i - 1][j], table[i][j - 1])", "0");
            case "lcs-range" -> reference.replace("    m = len(a)", "    table[100][100] = 0\n    m = len(a)");
            case "pair-reuse" -> reference.replace("while left < right:", "while left <= right:");
            case "window-negative" -> reference.replace("    best = total", "    best = 0");
            default -> throw new IllegalArgumentException(scenario);
        };
        String testId = switch (scenario) {
            case "search-last" -> "at-end";
            case "split-empty" -> "split-example";
            case "join-mutate" -> "join-example";
            case "trie-prefix", "trie-prune" -> "trie-example";
            case "permutation-restore", "combination-repeat", "subset-restore" -> "generation-example";
            case "queen-restore" -> "nqueen-example";
            case "activity-sort" -> "activity-example";
            case "memo-store" -> "fibonacci-example";
            case "memo-reuse" -> "cached-result";
            case "knapsack-reuse" -> "no-reuse";
            case "lcs-substring" -> "no-reset";
            case "lcs-range" -> "lcs-example";
            case "pair-reuse" -> "single-no-reuse";
            case "window-negative" -> "negative-example";
            default -> throw new IllegalArgumentException(scenario);
        };
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(directory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        Assertions.assertNotEquals(reference, mistake);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, mistake, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), scenario);
        TestExecutionResult actual = result.tests().getFirst();
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status(), actual.toString());
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && Integer.valueOf(expected.path("exitCode").asInt()).equals(actual.exitCode())
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), scenario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"activity-tie", "pair-alternative"})
    @DisplayName("다른 유효한 활동 선택과 인덱스 쌍도 허용합니다.")
    void execute_success_withAlternativeValidAnswer(String scenario) throws Exception {
        // given
        String exerciseId;
        String code;
        String input;
        String expected;
        if (scenario.equals("activity-tie")) {
            exerciseId = "greedy-activity-selection";
            String reference = Files.readString(Path.of("../content", exerciseId, "python/reference.py"));
            code = reference.replace("activity.end, activity.start, activity.id", "activity.end, activity.start, -activity.id");
            Assertions.assertNotEquals(reference, code);
            input = "SELECT 3\n0 1\n0 1\n1 2\n";
            expected = "SELECTED 2\n";
        } else {
            exerciseId = "two-pointer-pair";
            code = """
                    def two_sum(values, n, target):
                        for right in range(1, n):
                            for left in range(right):
                                if values[left] + values[right] == target:
                                    return left, right
                        return -1, -1
                    """;
            input = "LOAD 4\n1 2 3 4\nCHECK 5\n";
            expected = "FOUND\n";
        }
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, code,
                Files.readString(Path.of("../content", exerciseId, "python/harness.py")), List.of(new TestInput(scenario, input)));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        TestExecutionResult actual = result.tests().getFirst();
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
        Assertions.assertEquals(0, actual.exitCode());
        Assertions.assertEquals(expected, actual.stdout());
        Assertions.assertTrue(actual.stderr().isBlank());
    }

    @AfterEach
    void verify_cleanedUp() throws Exception {
        fixture.assertCleanedUp();
    }
}
