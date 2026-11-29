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
 * Python 탐색 범위·그래프 연결·경로·사이클 오답 검증
 *
 * @author Joo
 * @since 2026.11
 */
@EnabledIfSystemProperty(named = "algosteady.docker.tests", matches = "true")
class PythonGraphContentDockerTests {

    private final DockerExecutionFixture fixture = new DockerExecutionFixture();

    @ParameterizedTest
    @ValueSource(strings = {"search-range", "reverse-edge", "mst-cycle", "unreachable", "matrix-range", "topological-cycle"})
    @DisplayName("범위·역방향 연결·도달 불가·사이클을 잘못 처리한 구현을 구분합니다.")
    void execute_fail_withBrokenContract(String scenario) throws Exception {
        // given
        String exerciseId = switch (scenario) {
            case "search-range" -> "search-binary-iterative";
            case "reverse-edge" -> "graph-list";
            case "mst-cycle" -> "graph-kruskal";
            case "unreachable" -> "graph-bellman-ford";
            case "matrix-range" -> "graph-floyd-warshall";
            case "topological-cycle" -> "graph-topological";
            default -> throw new IllegalArgumentException(scenario);
        };
        Path directory = Path.of("../content", exerciseId, "python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String mistake = switch (scenario) {
            case "search-range" -> reference.replace("    while low <= high:", "    low = 0\n    high = 2\n    while low <= high:");
            case "reverse-edge" -> reference.replace("    g.adj_list[v] = GraphNode(u, g.adj_list[v])", "    pass");
            case "mst-cycle" -> reference.replace("        if start_root == end_root:\n            continue", "        if False:\n            continue");
            case "unreachable" -> reference.replace("distance[edge.start] != INF and ", "");
            case "matrix-range" -> reference.replace("range(g.n)", "range(MAX_VERTICES)");
            case "topological-cycle" -> reference.replace("    if count != g.n:\n        return -1", "    if count != g.n:\n        return g.n");
            default -> throw new IllegalArgumentException(scenario);
        };
        String input = switch (scenario) {
            case "search-range" -> "LOAD 3 1 2 3\nSEARCH 1 1 2\n";
            case "reverse-edge" -> "INIT 2\nEDGE 0 1\nSHOW\n";
            case "mst-cycle" -> "INIT 4\nEDGE 0 1 1\nEDGE 1 2 1\nEDGE 0 2 1\nEDGE 2 3 10\nMST\n";
            case "unreachable" -> "INIT 3\nEDGE 1 2 -5\nPATH 0\n";
            case "matrix-range" -> "INIT 2\nEDGE 0 1 4\nALL\n";
            case "topological-cycle" -> "INIT 2\nEDGE 0 1\nEDGE 1 0\nSORT\n";
            default -> throw new IllegalArgumentException(scenario);
        };
        String expected = switch (scenario) {
            case "search-range" -> "SEARCH -1\n";
            case "reverse-edge" -> "LIST 2\n0: 1\n1: 0\n";
            case "mst-cycle" -> "MST 3 12\n";
            case "unreachable" -> "DIST 0 INF INF\n";
            case "matrix-range" -> "DIST\n0 4\nINF 0\n";
            case "topological-cycle" -> "CYCLE\n";
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, mistake, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput(scenario, input)));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        TestExecutionResult actual = result.tests().getFirst();
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
        Assertions.assertFalse(Integer.valueOf(0).equals(actual.exitCode()) && actual.stderr().isBlank() && expected.equals(actual.stdout()), scenario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mst-tie", "topological-tie"})
    @DisplayName("동률에서 다른 유효한 최소 신장 트리·위상 순서도 허용합니다.")
    void execute_success_withAlternativeValidOrder(String scenario) throws Exception {
        // given
        String exerciseId = scenario.equals("mst-tie") ? "graph-kruskal" : "graph-topological";
        Path directory = Path.of("../content", exerciseId, "python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String variant;
        String input;
        String expected;
        if (scenario.equals("mst-tie")) {
            variant = reference.replace("key=lambda edge: edge.weight", "key=lambda edge: (edge.weight, -edge.start, -edge.end)");
            input = "INIT 3\nEDGE 0 1 1\nEDGE 1 2 1\nEDGE 0 2 1\nMST\n";
            expected = "MST 2 2\n";
        } else {
            variant = reference.replace("deque(vertex for vertex in range(g.n) if", "deque(vertex for vertex in reversed(range(g.n)) if");
            input = "INIT 3\nEDGE 0 2\nEDGE 1 2\nSORT\n";
            expected = "ORDER_VALID 3\n";
        }
        Assertions.assertNotEquals(reference, variant);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, variant, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput(scenario, input)));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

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
