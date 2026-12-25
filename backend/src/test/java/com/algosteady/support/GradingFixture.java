package com.algosteady.support;

import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.service.CodeExecutionService;
import com.algosteady.judging.runner.service.ExecutionPool;
import org.mockito.Mockito;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.function.Consumer;

/**
 * 테스트 트랜잭션에서 접수와 실제 채점 처리 시점을 분리하고 Docker 결과만 대체
 *
 * @author Joo
 * @since 2026.12
 */
public class GradingFixture {

    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private ExecutionResult result;

    public GradingFixture(ExecutionPool pool, CodeExecutionService runner) throws Exception {
        Mockito.doAnswer(call -> {
            tasks.add(call.getArgument(0));
            return null;
        }).when(pool).submitGrading(Mockito.any());
        Mockito.when(runner.execute(Mockito.any(), Mockito.any())).thenAnswer(call -> {
            Consumer<TestExecutionResult> onTest = call.getArgument(1);
            result.tests().forEach(onTest);
            return result;
        });
    }

    /** 다음 제출에 지정된 결과를 전달하고 실제 저장까지 처리 */
    public void finish(ExecutionResult result) {
        this.result = result;
        tasks.remove().run();
    }

    /** 컴파일 실패도 제출 이력에 남는지 확인 */
    public void compilationFailure() {
        finish(new ExecutionResult(new PreparationResult(PreparationResult.Status.FAILED, "", "error", 1, null), List.of()));
    }
}
