package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestInput;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Python 노드 콘텐츠의 고리·참조 동일성 검사 검증
 *
 * @author Joo
 * @since 2026.11
 */
@EnabledIfSystemProperty(named = "algosteady.docker.tests", matches = "true")
class PythonNodeContentDockerTests {

    private final DockerExecutionFixture fixture = new DockerExecutionFixture();

    @Test
    @DisplayName("원형 리스트의 자기 연결이 빠진 구현을 거부합니다.")
    void execute_fail_withBrokenCircularLink() throws Exception {
        // given
        Path directory = Path.of("../content/list-circular/python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String mistake = reference.replace("node.link = node", "node.link = None");
        Assertions.assertNotEquals(reference, mistake);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, mistake, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput("broken-link", "INIT 0\nINSERT_FIRST 0 7\nSTATE 0\n")));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        Assertions.assertNotEquals(0, result.tests().getFirst().exitCode());
        Assertions.assertTrue(result.tests().getFirst().stderr().contains("잘못된 원형 리스트 연결"));
    }

    @Test
    @DisplayName("BST 탐색에서 값이 같은 복제 노드를 반환하면 거부합니다.")
    void execute_fail_withCopiedSearchResult() throws Exception {
        // given
        Path directory = Path.of("../content/tree-bst/python");
        String reference = Files.readString(directory.resolve("reference.py"));
        String mistake = reference.replace("if key == node.key:\n        return node", "if key == node.key:\n        return TreeNode(node.key)");
        Assertions.assertNotEquals(reference, mistake);
        ExecutionRequest request = new ExecutionRequest(LanguageSpec.PYTHON, mistake, Files.readString(directory.resolve("harness.py")),
                List.of(new TestInput("copied-node", "NEW 0 7\nSEARCH 0 7\n")));

        // when
        ExecutionResult result = fixture.codeExecutionService.execute(request, test -> {});

        // then
        Assertions.assertEquals(PreparationResult.Status.SUCCEEDED, result.preparation().status());
        Assertions.assertNotEquals(0, result.tests().getFirst().exitCode());
        Assertions.assertTrue(result.tests().getFirst().stderr().contains("조회 반환 참조 또는 원본 보존 오류"));
    }

    @AfterEach
    void verify_cleanedUp() throws Exception {
        fixture.assertCleanedUp();
    }
}
