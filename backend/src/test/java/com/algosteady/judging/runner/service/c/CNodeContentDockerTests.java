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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * C 연결 리스트와 트리의 노드·순회 오답 검증
 *
 * @author Joo
 * @since 2026.12
 */
class CNodeContentDockerTests extends DockerExecutionFixture {

    @Test
    @DisplayName("연결 리스트의 연결 손실·잘못된 head·해제 누락 오답을 구분합니다.")
    void execute_success_detectsSinglyLinkedListMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/list-singly/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "insert-first-many", reference.replace("p->link = head;", "p->link = NULL;"),
                "insert-after-middle", reference.replace("pre->link = p;", "pre->link = p; head = p;"),
                "delete-after-tail", reference.replace("free(removed);\n    return head;\n}\n\nvoid print_list", "free(removed);\n    return pre;\n}\n\nvoid print_list"),
                "memory-first", reference.replace("free(removed);", "(void)removed;"));

        for (Map.Entry<String, String> mistake : mistakes.entrySet()) {
            JsonNode test = tests.valueStream().filter(item -> item.path("id").asString().equals(mistake.getKey())).findFirst().orElseThrow();
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.C, mistake.getValue(), harness, List.of(new TestInput(mistake.getKey(), test.path("input").asString())));

            // when
            ExecutionResult result = codeExecutionService.execute(request, actual -> {});

            // then
            Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
            TestExecutionResult actual = result.tests().getFirst();
            Assertions.assertEquals(TestExecutionResult.Status.COMPLETED, actual.status());
            Assertions.assertNotEquals(test.path("expected").path("stdout").asString(), actual.stdout(), mistake.getKey());
        }
    }

    @Test
    @DisplayName("원형 리스트의 head 갱신·자기 연결·중복 출력 오답을 구분합니다.")
    void execute_success_detectsCircularListMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/list-circular/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "first-many", reference.replace("head->link = node;", "head->link = node; head = node;"),
                "last-many", reference.replace("head->link = node;\n        head = node;", "head->link = node;"),
                "one-self-last", reference.replace("node->link = head;", "node->link = NULL;"),
                "print-single", reference.replace("printf(\"\\n\");", "printf(\"%d->\\n\", head->data);"));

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
    @DisplayName("이중 리스트의 역방향 연결·헤드 보호·해제·출력 오답을 구분합니다.")
    void execute_success_detectsDoublyListMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/list-doubly/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "links-one", reference.replace("before->rlink->llink = node;", ""),
                "delete-middle", reference.replace("removed->rlink->llink = removed->llink;", ""),
                "head-preserves", reference.replace("if (removed == head) return;", "if (removed == head) removed = head->rlink;"),
                "memory-one", reference.replace("free(removed);", "(void)removed;"),
                "print-single", reference.replace("p != phead;", "p != phead && p->rlink != phead;"));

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
    @DisplayName("연결 스택의 연결 손실·조회 시 삭제·해제 누락·공백 처리 오답을 구분합니다.")
    void execute_success_detectsLinkedStackMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/stack-linked/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "push-many", reference.replace("node->link = s->top;", "node->link = NULL;"),
                "peek-one", reference.replace("return s->top->data;", "return pop(s);"),
                "memory-one", reference.replace("free(removed);", "(void)removed;"),
                "empty-pop", reference.replace("exit(1);", "exit(0);"),
                "full-always-zero", reference.replace("return 0;", "return !is_empty(s);"));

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
    @DisplayName("연결 큐의 연결 손실·rear 초기화·해제 누락·공백 처리 오답을 구분합니다.")
    void execute_success_detectsLinkedQueueMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/queue-linked/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "enqueue-many", reference.replace("q->rear->link = node;", ""),
                "ends-last-delete", reference.replace("if (q->front == NULL) q->rear = NULL;", ""),
                "memory-one", reference.replace("free(removed);", "(void)removed;"),
                "empty-dequeue", reference.replace("exit(1);", "exit(0);"),
                "full-always-zero", reference.replace("return 0;", "return !is_empty(q);"),
                "print-many", reference.replace("QueueNode *p = q->front;", "QueueNode *p = q->rear;"));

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
    @DisplayName("연결 덱의 역방향 링크·마지막 삭제·조회 시 삭제·해제 누락 오답을 구분합니다.")
    void execute_success_detectsLinkedDequeMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/deque-linked/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "add-front-many", reference.replace("else q->front->llink = node;", ""),
                "delete-front-links", reference.replace("else q->front->llink = NULL;", ""),
                "delete-rear-only", reference.replace("if (q->rear == NULL) q->front = NULL;", "if (q->rear == NULL) (void)q;"),
                "get-rear-preserves", reference.replace("return q->rear->data;", "return delete_rear(q);"),
                "memory-rear", reference.replace("free(removed);", "(void)removed;"),
                "empty-delete-front", reference.replace("exit(1);", "exit(0);"));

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
    @DisplayName("이진 트리의 값 손실·좌우 반전·자식 초기화·기존 노드 변경 오답을 구분합니다.")
    void execute_success_detectsBinaryTreeMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-binary/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "leaf-one", reference.replace("node->data = data;", "node->data = 0;"),
                "both-example", reference.replace("node->left = left;", "node->left = right;").replace("node->right = right;", "node->right = left;"),
                "left-one", reference.replace("node->left = left;", "node->left = NULL;"),
                "preserves-children", reference.replace("return node;", "if (left != NULL) left->data = -999; return node;"),
                "memory-parent", reference.replace("return node;", "if (left != NULL) malloc(sizeof(TreeNode)); return node;"));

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
    @DisplayName("전위 순회의 루트 방문 지연·좌우 반전·누락·트리 변경 오답을 구분합니다.")
    void execute_success_detectsPreorderMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-preorder/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "root-example", reference.replace("printf(\"[%d] \", root->data);\n        preorder(root->left);", "preorder(root->left);\n        printf(\"[%d] \", root->data);"),
                "left-subtree", reference.replace("preorder(root->left);\n        preorder(root->right);", "preorder(root->right);\n        preorder(root->left);"),
                "sparse-right", reference.replace("preorder(root->right);", ""),
                "preserve-both", reference.replace("printf(\"[%d] \", root->data);", "printf(\"[%d] \", root->data); root->data = -999;"),
                "leaf-zero", reference.replace("if (root != NULL)", "if (root != NULL && root->data != 0)"));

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
    @DisplayName("중위 순회의 출력 위치·좌우 반전·노드 누락·트리 변경 오답을 구분합니다.")
    void execute_success_detectsInorderMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-inorder/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "root-example", reference.replace("inorder(root->left);\n        printf(\"[%d] \", root->data);", "printf(\"[%d] \", root->data);\n        inorder(root->left);"),
                "left-subtree", reference.replace("root->left", "root->temporary").replace("root->right", "root->left").replace("root->temporary", "root->right"),
                "sparse-right", reference.replace("inorder(root->right);", ""),
                "preserve-both", reference.replace("printf(\"[%d] \", root->data);", "printf(\"[%d] \", root->data); root->data = -999;"),
                "leaf-zero", reference.replace("if (root != NULL)", "if (root != NULL && root->data != 0)"));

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
    @DisplayName("후위 순회의 부모 조기 방문·좌우 반전·노드 누락·트리 변경 오답을 구분합니다.")
    void execute_success_detectsPostorderMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-postorder/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "root-example", reference.replace("postorder(root->right);\n        printf(\"[%d] \", root->data);", "printf(\"[%d] \", root->data);\n        postorder(root->right);"),
                "left-subtree", reference.replace("postorder(root->left);\n        postorder(root->right);", "postorder(root->right);\n        postorder(root->left);"),
                "sparse-right", reference.replace("postorder(root->right);", ""),
                "preserve-both", reference.replace("printf(\"[%d] \", root->data);", "printf(\"[%d] \", root->data); root->data = -999;"),
                "leaf-zero", reference.replace("if (root != NULL)", "if (root != NULL && root->data != 0)"));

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
    @DisplayName("레벨 순회의 깊이·좌우 순서·누락·트리 변경 오답을 구분합니다.")
    void execute_success_detectsLevelOrderMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-level-order/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "root-example", reference.replace("TreeNode *node = dequeue(&q);", "TreeNode *node = q.data[q.rear--];"),
                "left-subtree", reference.replace("if (node->left != NULL) enqueue(&q, node->left);\n        if (node->right != NULL) enqueue(&q, node->right);", "if (node->right != NULL) enqueue(&q, node->right);\n        if (node->left != NULL) enqueue(&q, node->left);"),
                "sparse-right", reference.replace("if (node->right != NULL) enqueue(&q, node->right);", ""),
                "preserve-both", reference.replace("printf(\"[%d] \", node->data);", "printf(\"[%d] \", node->data); node->left = NULL;"),
                "leaf-zero", reference.replace("if (root == NULL) return;", "if (root == NULL || root->data == 0) return;"));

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
    @DisplayName("이진 탐색 트리의 탐색·중복·삭제 연결·후계자·해제 오답을 구분합니다.")
    void execute_success_detectsBstMistakes() throws Exception {
        // given
        Path contentDirectory = Path.of("../content/tree-bst/c");
        String reference = Files.readString(contentDirectory.resolve("reference.c"));
        String harness = Files.readString(contentDirectory.resolve("harness.c"));
        JsonNode tests = JsonMapper.builder().build().readTree(Files.readString(contentDirectory.resolve("tests.json")));
        Map<String, String> mistakes = Map.of(
                "search-branches", reference.replace("if (key < node->key) return search(node->left, key);", "if (key < node->key) return search(node->right, key);"),
                "insert-order", reference.replace("node->left = insert_node(node->left, key);", "insert_node(node->left, key);"),
                "duplicate-root", reference.replace("else if (key > node->key) node->right = insert_node(node->right, key);", "else node->right = insert_node(node->right, key);"),
                "minimum-deep", reference.replace("while (current->left != NULL) current = current->left;", "if (current->left != NULL) current = current->left;"),
                "delete-root-left", reference.replace("TreeNode *next = root->left;", "TreeNode *next = NULL;"),
                "delete-successor-deep", reference.replace("root->right = delete_node(root->right, next->key);", "root->right = NULL;"),
                "memory-release", reference.replace("free(root);", ""),
                "search-preserve", reference.replace("if (key == node->key) return node;", "if (key == node->key) { node->left = NULL; return node; }"));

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
}
