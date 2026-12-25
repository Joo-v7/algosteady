package com.algosteady.judging.runner.service.c;

import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import com.algosteady.judging.runner.service.DockerExecutionFixture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * C 그래프 알고리즘 오답과 복수 정답 검증
 *
 * @author Joo
 * @since 2026.12
 */
class CGraphContentDockerTests extends DockerExecutionFixture {

    @ParameterizedTest
    @ValueSource(strings = {"matrix", "list", "dfs", "bfs"})
    @DisplayName("그래프의 역방향 간선·노드 해제·방문 순서·FIFO 오답을 구분합니다.")
    void execute_success_detectsGraphMistakes(String implementation) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/graph-" + implementation + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (implementation) {
            case "matrix" -> reference.replace("g->adj_mat[v][u] = 1;", "g->adj_mat[v][u] = 0;");
            case "list" -> reference.replace("free(p);", "(void)p;");
            case "dfs" -> reference.replace("for (int w = 0; w < g->n; w++)", "for (int w = g->n - 1; w >= 0; w--)");
            case "bfs" -> reference.replace("return q->data[q->front];", "return q->data[q->rear];");
            default -> throw new IllegalArgumentException(implementation);
        };
        Assertions.assertNotEquals(reference, mistake);
        String testId = switch (implementation) {
            case "list" -> "free-nodes";
            case "bfs" -> "branch-depth";
            default -> "graph-example";
        };
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), implementation);
    }

    @ParameterizedTest
    @ValueSource(strings = {"kruskal-cycle", "kruskal-cost", "prim-path", "prim-zero", "prim-disconnected"})
    @DisplayName("최소 신장 트리의 사이클·최소 비용·0 가중치·연결 실패 오답을 구분합니다.")
    void execute_success_detectsMstMistakes(String scenario) throws Exception {
        // given
        String algorithm = scenario.startsWith("kruskal") ? "kruskal" : "prim";
        Path contentDirectory = Path.of("../content/graph-" + algorithm + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (scenario) {
            case "kruskal-cycle" -> reference.replace("parent[start_root] = end_root;", "(void)end_root;");
            case "kruskal-cost" -> reference.replace("(a->weight > b->weight) - (a->weight < b->weight)", "(a->weight < b->weight) - (a->weight > b->weight)");
            case "prim-path" -> reference.replace("distance[next] = g->weight[vertex][next];", "distance[next] = distance[vertex] + g->weight[vertex][next];");
            case "prim-zero" -> reference.replace("!selected[next] && g->weight", "!selected[next] && g->weight[vertex][next] != 0 && g->weight");
            case "prim-disconnected" -> reference.replace("distance[vertex] == INF) return -1;", "distance[vertex] == INF) return count;");
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        String testId = switch (scenario) {
            case "kruskal-cycle" -> "cycle-choice";
            case "prim-path" -> "edge-key-not-path";
            case "prim-zero" -> "zero-weight";
            case "prim-disconnected" -> "isolated-vertex";
            default -> "weighted-example";
        };
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), scenario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"kruskal", "prim"})
    @DisplayName("동률에서 다른 간선을 선택한 최소 신장 트리도 허용합니다.")
    void execute_success_withAlternativeMst(String algorithm) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/graph-" + algorithm + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String alternative;
        if (algorithm.equals("kruskal")) {
            alternative = reference.replace("return (a->weight > b->weight) - (a->weight < b->weight);",
                    "if (a->weight == b->weight) return b->start - a->start; return (a->weight > b->weight) - (a->weight < b->weight);");
        } else {
            alternative = reference.replace("distance[i] < distance[vertex]", "distance[i] <= distance[vertex]")
                    .replace("g->weight[vertex][next] < distance[next]", "g->weight[vertex][next] != INF && g->weight[vertex][next] <= distance[next]");
        }
        Assertions.assertNotEquals(reference, alternative);
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals("equal-weights"))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, alternative, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput("equal-weights", test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        TestExecutionResult actual = result.tests().getFirst();
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
        Assertions.assertEquals(test.path("expected").path("stdout").asString(), actual.stdout());
        Assertions.assertEquals(0, actual.exitCode());
        Assertions.assertTrue(actual.stderr().isBlank());
    }

    @ParameterizedTest
    @ValueSource(strings = {"dijkstra-edge", "dijkstra-zero", "bellman-passes", "bellman-infinity", "bellman-cycle", "bellman-unreachable-cycle"})
    @DisplayName("최단 경로의 누적 거리·0 가중치·완화 횟수·음수 사이클 판정 오답을 구분합니다.")
    void execute_success_detectsShortestPathMistakes(String scenario) throws Exception {
        // given
        String algorithm = scenario.startsWith("dijkstra") ? "dijkstra" : "bellman-ford";
        Path contentDirectory = Path.of("../content/graph-" + algorithm + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (scenario) {
            case "dijkstra-edge" -> reference.replace("distance[next] = distance[vertex] + g->weight[vertex][next];", "distance[next] = g->weight[vertex][next];");
            case "dijkstra-zero" -> reference.replace("g->weight[vertex][next] != INF", "g->weight[vertex][next] != INF && g->weight[vertex][next] != 0");
            case "bellman-passes" -> reference.replace("pass < g->n - 1", "pass < 1");
            case "bellman-infinity", "bellman-unreachable-cycle" -> reference.replace("distance[edge.from] != INF", "1");
            case "bellman-cycle" -> reference.replace("return 0;", "return 1;");
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        String testId = switch (scenario) {
            case "dijkstra-edge" -> "edge-not-total";
            case "dijkstra-zero" -> "zero-weight";
            case "bellman-passes" -> "reverse-chain";
            case "bellman-infinity" -> "separate-components";
            case "bellman-cycle" -> "reachable-negative-cycle";
            case "bellman-unreachable-cycle" -> "unreachable-negative-cycle";
            default -> throw new IllegalArgumentException(scenario);
        };
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), scenario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"loop-order", "infinity-left", "infinity-right", "isolated-negative-cycle", "initialization"})
    @DisplayName("플로이드–워셜의 반복 순서·INF 처리·음수 사이클·초기화 오답을 구분합니다.")
    void execute_success_detectsFloydWarshallMistakes(String scenario) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/graph-floyd-warshall/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (scenario) {
            case "loop-order" -> reference.replace("for (int k = 0; k < g->n; k++) {\n        for (int i = 0; i < g->n; i++) {",
                    "for (int i = 0; i < g->n; i++) {\n        for (int k = 0; k < g->n; k++) {");
            case "infinity-left" -> reference.replace("distance[i][k] != INF", "1");
            case "infinity-right" -> reference.replace("distance[k][j] != INF", "1");
            case "isolated-negative-cycle" -> reference.replace("return 0;", "return 1;");
            case "initialization" -> reference.replace("distance[i][j] = g->weight[i][j];", "distance[i][j] = 0;");
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        String testId = scenario.equals("initialization") ? "all-pairs-example" : scenario;
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), scenario);
    }

    @ParameterizedTest
    @ValueSource(strings = {"direction", "decrement", "early-enqueue", "partial-cycle", "missing-vertex"})
    @DisplayName("위상 정렬의 진입 차수 방향·감소·조기 삽입·부분 사이클·정점 누락 오답을 구분합니다.")
    void execute_success_detectsTopologicalMistakes(String scenario) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/graph-topological/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (scenario) {
            case "direction" -> reference.replace("in_degree[to]++;", "in_degree[from]++;");
            case "decrement" -> reference.replace("in_degree[next]--;", "(void)next;");
            case "early-enqueue" -> reference.replace("if (in_degree[next] == 0)", "if (in_degree[next] >= 0)");
            case "partial-cycle" -> reference.replace("if (count != g->n) return -1;", "if (count == 0) return -1;");
            case "missing-vertex" -> reference.replace("order[count++] = vertex;", "order[count++] = 0;");
            default -> throw new IllegalArgumentException(scenario);
        };
        Assertions.assertNotEquals(reference, mistake);
        String testId = switch (scenario) {
            case "direction" -> "reverse-chain";
            case "partial-cycle" -> "source-before-cycle";
            default -> "diamond";
        };
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals(testId))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput(testId, test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), scenario);
    }

    @Test
    @DisplayName("기준 코드와 다른 유효한 위상 정렬 순서도 허용합니다.")
    void execute_success_withAlternativeTopologicalOrder() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/graph-topological/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String alternative = reference.replace("for (int v = 0; v < g->n; v++)", "for (int v = g->n - 1; v >= 0; v--)")
                .replace("for (int next = 0; next < g->n; next++)", "for (int next = g->n - 1; next >= 0; next--)");
        Assertions.assertNotEquals(reference, alternative);
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        List<TestInput> inputs = new ArrayList<>();
        tests.forEach(test -> inputs.add(new TestInput(test.path("id").asString(), test.path("input").asString())));
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, alternative, Files.readString(contentDirectory.resolve("harness.c")), inputs);

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status(), result.preparation().toString());
        Assertions.assertEquals(tests.size(), result.tests().size());
        for (int index = 0; index < tests.size(); index++) {
            TestExecutionResult actual = result.tests().get(index);
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertEquals(tests.get(index).path("expected").path("stdout").asString(), actual.stdout(), actual.testId());
            Assertions.assertEquals(0, actual.exitCode(), actual.testId());
            Assertions.assertTrue(actual.stderr().isBlank(), actual.testId());
        }
    }
}
