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
import java.util.List;
import java.util.Map;

/**
 * C 스택·큐·힙·해시·서로소 집합과 정렬 오답 검증
 *
 * @author Joo
 * @since 2026.12
 */
class CStructureContentDockerTests extends DockerExecutionFixture {

    @Test
    @DisplayName("용량 확장 누락·값 손실·조회 시 삭제 오답을 구분합니다.")
    void execute_success_detectsDynamicStackMistakes() throws Exception {
        // given
        Path dynamicContent = Path.of("../content/stack-dynamic/c");
        String reference = Files.readString(dynamicContent.resolve("reference.c"));
        String harness = Files.readString(dynamicContent.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(dynamicContent.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "growth-boundaries", reference.replace("if (is_full(s)) {", "if (is_full(s)) { return;"),
                "growth-preserves-values", reference.replace("s->data = data;", "s->data = data; s->data[0] = -999;"),
                "peek-one", reference.replace("return s->data[s->top];", "return s->data[(s->top)--];"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            JsonNode test = tests.valueStream().filter(item -> item.path("id").asString().equals(mistake.getKey())).findFirst().orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            Assertions.assertNotEquals(test.path("expected").path("stdout").asString(), result.tests().getFirst().stdout(), mistake.getKey());
        }
    }

    @Test
    @DisplayName("선형 큐의 FIFO·앞 공간 재사용·오류 종료 오답을 구분합니다.")
    void execute_success_detectsLinearQueueMistakes() throws Exception {
        // given
        Path queueContent = Path.of("../content/queue-linear/c");
        String reference = Files.readString(queueContent.resolve("reference.c"));
        String harness = Files.readString(queueContent.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(queueContent.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "dequeue-fifo", reference.replace("return q->data[++(q->front)];", "q->front++; return q->data[q->rear];"),
                "linear-full-after-delete", reference.replace("if (is_full(q)) {", "if (is_full(q) && q->front == -1) {").replace("q->data[++(q->rear)] = item;", "q->rear = (q->rear + 1) % MAX_QUEUE_SIZE; q->data[q->rear] = item;"),
                "empty-dequeue", reference.replace("exit(1);", "exit(0);"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            JsonNode test = tests.valueStream().filter(item -> item.path("id").asString().equals(mistake.getKey())).findFirst().orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mistake.getKey());
        }
    }

    @Test
    @DisplayName("원형 큐의 포화 판정·순환 범위·조회 시 삭제 오답을 구분합니다.")
    void execute_success_detectsCircularQueueMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/queue-circular/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "full-after-wrap", reference.replace("(q->rear + 1) % MAX_QUEUE_SIZE == q->front", "q->rear == MAX_QUEUE_SIZE - 1"),
                "wrap-repeat", reference.replace("q->rear = (q->rear + 1) % MAX_QUEUE_SIZE;", "q->rear = (q->rear + 1) % (MAX_QUEUE_SIZE - 1);"),
                "peek-one", reference.replace("return q->data[(q->front + 1) % MAX_QUEUE_SIZE];", "q->front = (q->front + 1) % MAX_QUEUE_SIZE; return q->data[q->front];"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            JsonNode test = tests.valueStream().filter(item -> item.path("id").asString().equals(mistake.getKey())).findFirst().orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mistake.getKey());
        }
    }

    @Test
    @DisplayName("덱의 앞 삽입·뒤 삭제·조회·포화 판정 오답을 구분합니다.")
    void execute_success_detectsDequeMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/deque-circular/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "add-front-one", reference.replace("(q->front - 1 + MAX_QUEUE_SIZE)", "(q->front + 1)"),
                "delete-rear-order", reference.replace("return q->data[previous];", "return q->data[q->rear];"),
                "get-front-preserves", reference.replace("return q->data[(q->front + 1) % MAX_QUEUE_SIZE];", "q->front = (q->front + 1) % MAX_QUEUE_SIZE; return q->data[q->front];"),
                "full-front-reverse", reference.replace("(q->rear + 1) % MAX_QUEUE_SIZE == q->front", "q->rear == MAX_QUEUE_SIZE - 1"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            JsonNode test = tests.valueStream().filter(item -> item.path("id").asString().equals(mistake.getKey())).findFirst().orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mistake.getKey());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"max", "min"})
    @DisplayName("힙의 비교·부모 이동·자식 선택·크기·오류 종료 오답을 구분합니다.")
    void execute_success_detectsHeapMistakes(String mode) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/heap-" + mode + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        String comparison = mode.equals("max") ? ">" : "<";
        String reversed = mode.equals("max") ? "<" : ">";
        Map<String, String> mistakes = Map.of(
                "insert-example", reference.replace("item.key " + comparison + " h->heap[i / 2].key", "item.key " + reversed + " h->heap[i / 2].key"),
                "insert-rise", reference.replace("i /= 2;", "i = 1;"),
                "child-right", reference.replace("if (child < h->heap_size &&", "if (0 &&"),
                "child-left-only", reference.replace("while (child <= h->heap_size)", "while (child < h->heap_size)"),
                "delete-size", reference.replace("h->heap[(h->heap_size)--]", "h->heap[h->heap_size]"),
                "init-empty", reference.replace("h->heap_size = 0;", "h->heap_size = 1;"),
                "full-boundary", reference.replace("h->heap_size == MAX_ELEMENT - 1", "h->heap_size == MAX_ELEMENT - 2"),
                "empty-initial", reference.replace("exit(1);", "exit(0);"),
                "zero-negative", reference.replace("h->heap[i] = item;", ""));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            Assertions.assertNotEquals(reference, mistake.getValue(), mistake.getKey());
            JsonNode test = tests.valueStream()
                    .filter(item -> item.path("id").asString().equals(mistake.getKey()))
                    .findFirst()
                    .orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mode + ":" + mistake.getKey());
        }

        // given
        String alternative = reference.replace("item.key " + comparison + " h->heap[i / 2].key", "item.key " + comparison + "= h->heap[i / 2].key")
                .replace("h->heap[child].key " + reversed + " h->heap[child + 1].key", "h->heap[child].key " + reversed + "= h->heap[child + 1].key");
        JsonNode duplicate = tests.valueStream()
                .filter(test -> test.path("id").asString().equals("duplicate"))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, alternative, harness, List.of(new TestInput("duplicate", duplicate.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        TestExecutionResult actual = result.tests().getFirst();
        Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
        Assertions.assertEquals(duplicate.path("expected").path("stdout").asString(), actual.stdout());
        Assertions.assertEquals(0, actual.exitCode());
        Assertions.assertTrue(actual.stderr().isBlank());
    }

    @Test
    @DisplayName("체이닝 해싱의 음수 버킷·충돌·중복·검색 주소·삭제 연결·할당 오류를 구분합니다.")
    void execute_success_detectsChainingMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/hash-chaining/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "hash-negative", reference.replace("return (key % TABLE_SIZE + TABLE_SIZE) % TABLE_SIZE;", "return key % TABLE_SIZE;"),
                "insert-collisions", reference.replace("else before->link = created;", "else ht[hash_value] = created;"),
                "duplicate-deep", reference.replace("if (node->item.key == item.key) return;", ""),
                "search-chain", reference.replace("if (node->item.key == item.key) return node;", "if (node->item.key == item.key) return ht[hash_value];"),
                "delete-head", reference.replace("if (before == NULL) ht[hash_value] = node->link;", "if (before == NULL) ht[hash_value] = NULL;"),
                "delete-middle", reference.replace("else before->link = node->link;", "else before->link = NULL;"),
                "memory-delete", reference.replace("free(node);", ""),
                "allocation-empty", reference.replace("exit(1);", "exit(0);"),
                "search-preserve", reference.replace("if (node->item.key == item.key) return node;", "if (node->item.key == item.key) { node->link = NULL; return node; }"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            Assertions.assertNotEquals(reference, mistake.getValue(), mistake.getKey());
            JsonNode test = tests.valueStream()
                    .filter(item -> item.path("id").asString().equals(mistake.getKey()))
                    .findFirst()
                    .orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mistake.getKey());
        }
    }

    @Test
    @DisplayName("유니온 파인드의 대표·합치기 방향·순환·부분 압축·다른 경로 변경 오답을 구분합니다.")
    void execute_success_detectsUnionFindMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/set-union-find/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "init-single", reference.replace("i < n;", "i < n - 1;"),
                "find-roots", reference.replace("if (parent[curr] == -1) return curr;", "if (parent[curr] == -1) return -1;"),
                "find-deep", reference.replace("return parent[curr] = set_find(parent[curr]);", "return parent[curr];"),
                "compress-all", reference.replace("return parent[curr] = set_find(parent[curr]);", "return set_find(parent[curr]);"),
                "compress-middle", reference.replace("return parent[curr] = set_find(parent[curr]);", "int root = curr; while (parent[root] != -1) root = parent[root]; parent[curr] = root; return root;"),
                "union-nonroots", reference.replace("if (root1 != root2) parent[root1] = root2;", "if (root1 != root2) parent[a] = b;"),
                "union-direction", reference.replace("parent[root1] = root2;", "parent[root2] = root1;"),
                "same-self", reference.replace("if (root1 != root2) parent[root1] = root2;", "parent[root1] = root2;"),
                "preserve-branch", reference.replace("return parent[curr] = set_find(parent[curr]);", "int root = set_find(parent[curr]); for (int i = 0; i < MAX_VERTICES; i++) { if (parent[i] == curr) parent[i] = root; } return parent[curr] = root;"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            Assertions.assertNotEquals(reference, mistake.getValue(), mistake.getKey());
            JsonNode test = tests.valueStream()
                    .filter(item -> item.path("id").asString().equals(mistake.getKey()))
                    .findFirst()
                    .orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            JsonNode expected = test.path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                    && expected.path("exitCode").asInt() == actual.exitCode()
                    && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), mistake.getKey());
        }

        // given
        String iterative = reference.replace("return parent[curr] = set_find(parent[curr]);", "int root = curr; while (parent[root] != -1) root = parent[root]; while (parent[curr] != -1) { int next = parent[curr]; parent[curr] = root; curr = next; } return root;");
        List<TestInput> inputs = tests.valueStream()
                .map(test -> new TestInput(test.path("id").asString(), test.path("input").asString()))
                .toList();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, iterative, harness, inputs);

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        Assertions.assertEquals(tests.size(), result.tests().size());
        for (int index = 0; index < tests.size(); index++) {
            TestExecutionResult actual = result.tests().get(index);
            JsonNode expected = tests.get(index).path("expected");
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertEquals(expected.path("stdout").asString(), actual.stdout(), actual.testId());
            Assertions.assertEquals(expected.path("exitCode").asInt(), actual.exitCode(), actual.testId());
            Assertions.assertEquals(expected.path("stderrRequired").asBoolean(), !actual.stderr().isBlank(), actual.testId());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"selection", "bubble", "insertion", "merge", "quick", "heap"})
    @DisplayName("정렬의 반복 범위·값 손실·재귀 누락·힙 복원 오답을 구분합니다.")
    void execute_success_detectsSortMistakes(String algorithm) throws Exception {
        // given
        Path contentDirectory = Path.of("../content/sort-" + algorithm + "/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String mistake = switch (algorithm) {
            case "selection" -> reference.replace("i < n - 1", "i < n - 2");
            case "bubble" -> reference.replace("i < n - 1", "i < 1");
            case "insertion" -> reference.replace("list[j + 1] = key;", "list[j + 1] = key + 1;");
            case "merge" -> reference.replace("sorted[k++] = list[j++];", "j++;");
            case "quick" -> reference.replace("quick_sort(list, left, q - 1);", "(void)left;");
            case "heap" -> reference.replace("list[child] < list[child + 1]", "list[child] > list[child + 1]");
            default -> throw new IllegalArgumentException(algorithm);
        };
        Assertions.assertNotEquals(reference, mistake);
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        JsonNode test = tests.valueStream()
                .filter(item -> item.path("id").asString().equals("sort-example"))
                .findFirst()
                .orElseThrow();
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake, Files.readString(contentDirectory.resolve("harness.c")),
                List.of(new TestInput("sort-example", test.path("input").asString())));

        // when
        ExecutionResult result = codeExecutionService.execute(request, actual -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        TestExecutionResult actual = result.tests().getFirst();
        JsonNode expected = test.path("expected");
        Assertions.assertFalse(expected.path("stdout").asString().equals(actual.stdout())
                && expected.path("exitCode").asInt() == actual.exitCode()
                && expected.path("stderrRequired").asBoolean() == !actual.stderr().isBlank(), algorithm);
    }
}
