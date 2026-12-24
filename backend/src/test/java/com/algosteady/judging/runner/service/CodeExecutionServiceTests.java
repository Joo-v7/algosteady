package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.config.RunnerProperties;
import com.algosteady.judging.runner.infrastructure.DockerContainerManager;
import com.algosteady.judging.runner.infrastructure.DockerExecutionSession;
import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 테스트 실행 순서·결과 전달·오류 시 정리 검증
 *
 * @author Joo
 * @since 2026.10
 */
class CodeExecutionServiceTests {

    private final DockerContainerManager dockerContainerManager = mock(DockerContainerManager.class);
    private final DockerExecutionSession executionSession = mock(DockerExecutionSession.class);
    private final RunnerProperties properties = new RunnerProperties(Map.of("c", "test"), Duration.ofSeconds(30),
            Duration.ofSeconds(2), Duration.ofSeconds(10), 1048576, 1, "512m", 128, 2, 20, Duration.ofMillis(100));
    private final ExecutionPool workers = new ExecutionPool(properties);
    private final CodeExecutionService codeExecutionService = new CodeExecutionService(dockerContainerManager, workers);

    private final ExecutionRequest executionRequest = new ExecutionRequest(LanguageSpec.C, "code", "harness",
            List.of(new TestInput("first", "1"), new TestInput("second", "2")));

    @AfterEach
    void stop() {
        workers.stop();
    }

    @Test
    @DisplayName("작업자와 큐가 모두 차면 예제와 제출을 거부하고 대기한 제출은 순서대로 처리합니다.")
    void rejectsBothKindsWhenQueueIsFull() throws Exception {
        // given
        RunnerProperties small = new RunnerProperties(Map.of("c", "test"), Duration.ofSeconds(30),
                Duration.ofSeconds(2), Duration.ofSeconds(10), 1048576, 1, "512m", 128, 1, 2, Duration.ofSeconds(1));
        ExecutionPool pool = new ExecutionPool(small);
        CountDownLatch resume = new CountDownLatch(1);
        List<Integer> order = new ArrayList<>();

        // when
        try {
            pool.submitGrading(() -> {
                try {
                    resume.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            });
            pool.submitGrading(() -> order.add(1));
            pool.submitGrading(() -> order.add(2));

            // then
            assertThrows(RejectedExecutionException.class, () -> pool.submitGrading(() -> order.add(3)));
            assertThrows(RejectedExecutionException.class, () -> pool.runExample(() -> null));
        } finally {
            resume.countDown();
            pool.stop();
        }

        assertEquals(List.of(1, 2), order);
    }

    @Test
    @DisplayName("예제 두 개가 동시에 실행되면 제출은 기다렸다가 실행하고 세 번째 예제는 시간 초과됩니다.")
    void sharesTwoSlotsBetweenExamplesAndGrading() throws Exception {
        // given
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch finish = new CountDownLatch(1);
        when(dockerContainerManager.open(any())).thenReturn(executionSession);
        when(executionSession.prepare()).thenAnswer(call -> {
            started.countDown();
            assertTrue(finish.await(5, TimeUnit.SECONDS));
            return prepared();
        });
        when(executionSession.execute(any())).thenAnswer(call ->
                result(call.<TestInput>getArgument(0).id(), TestExecutionResult.Status.COMPLETED));

        // when
        try (ExecutorService pool = Executors.newFixedThreadPool(3)) {
            Future<ExecutionResult> first = pool.submit(() -> codeExecutionService.executeExample(executionRequest));
            Future<ExecutionResult> second = pool.submit(() -> codeExecutionService.executeExample(executionRequest));
            assertTrue(started.await(3, TimeUnit.SECONDS));

            FutureTask<ExecutionResult> grading = new FutureTask<>(() -> codeExecutionService.execute(executionRequest, test -> {}));
            workers.submitGrading(grading);
            try {
                assertThrows(TimeoutException.class, () -> codeExecutionService.executeExample(executionRequest));
                assertThrows(TimeoutException.class, () -> grading.get(150, TimeUnit.MILLISECONDS));
                verify(dockerContainerManager, times(2)).open(any());
            } finally {
                finish.countDown();
            }

            // then
            first.get(2, TimeUnit.SECONDS);
            second.get(2, TimeUnit.SECONDS);
            grading.get(2, TimeUnit.SECONDS);
            verify(executionSession, times(3)).close();
        }
    }

    @Test
    @DisplayName("제출과 예제가 함께 실행 중이면 추가 예제는 컨테이너를 생성하지 않습니다.")
    void timesOutWhileBothKindsAreRunning() throws Exception {
        // given
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch finish = new CountDownLatch(1);
        when(dockerContainerManager.open(any())).thenReturn(executionSession);
        when(executionSession.prepare()).thenAnswer(call -> {
            started.countDown();
            assertTrue(finish.await(5, TimeUnit.SECONDS));
            return new PreparationResult(PreparationResult.Status.FAILED, "", "compiler error", 1, "");
        });

        // when
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            FutureTask<ExecutionResult> grading = new FutureTask<>(() -> codeExecutionService.execute(executionRequest, test -> {}));
            workers.submitGrading(grading);
            Future<ExecutionResult> example = pool.submit(() -> codeExecutionService.executeExample(executionRequest));

            // then
            try {
                assertTrue(started.await(3, TimeUnit.SECONDS));
                assertThrows(TimeoutException.class, () -> codeExecutionService.executeExample(executionRequest));
                verify(dockerContainerManager, times(2)).open(any());
            } finally {
                finish.countDown();
            }
            grading.get(2, TimeUnit.SECONDS);
            example.get(2, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("컨테이너 생성 실패 후에도 예제와 제출이 실행 자리를 다시 사용합니다.")
    void releasesSlotsAfterOpenFailure() throws Exception {
        // given
        when(dockerContainerManager.open(any())).thenThrow(new IOException("start failed"));

        // when / then
        assertThrows(IOException.class, () -> codeExecutionService.executeExample(executionRequest));
        assertThrows(IOException.class, () -> codeExecutionService.execute(executionRequest, test -> {}));
        assertThrows(IOException.class, () -> codeExecutionService.executeExample(executionRequest));
    }

    @Test
    @DisplayName("다음 테스트 전에 완료 결과를 전달합니다.")
    void reportsResultsBeforeStartingTheNextTest() throws Exception {
        // given
        when(dockerContainerManager.open(executionRequest)).thenReturn(executionSession);
        when(executionSession.prepare()).thenReturn(prepared());
        TestExecutionResult first = result("first", TestExecutionResult.Status.TIME_LIMIT_EXCEEDED);
        TestExecutionResult second = result("second", TestExecutionResult.Status.COMPLETED);
        List<TestExecutionResult> delivered = new ArrayList<>();
        when(executionSession.execute(executionRequest.tests().getFirst())).thenReturn(first);
        when(executionSession.execute(executionRequest.tests().getLast())).thenAnswer(call -> {
            assertEquals(List.of(first), delivered);
            return second;
        });

        // when
        ExecutionResult execution = codeExecutionService.execute(executionRequest, delivered::add);

        // then
        assertEquals(List.of(first, second), execution.tests());
        assertEquals(execution.tests(), delivered);
        verify(executionSession).prepare();
        verify(executionSession).close();
    }

    @Test
    @DisplayName("준비 실패 시 테스트를 실행하지 않습니다.")
    void preparationFailureDoesNotRunTests() throws Exception {
        // given
        when(dockerContainerManager.open(executionRequest)).thenReturn(executionSession);
        when(executionSession.prepare()).thenReturn(new PreparationResult(PreparationResult.Status.FAILED,
                "", "compiler error", 1, ""));
        List<TestExecutionResult> delivered = new ArrayList<>();

        // when
        ExecutionResult execution = codeExecutionService.execute(executionRequest, delivered::add);

        // then
        assertEquals(2, delivered.size());
        assertTrue(execution.tests().stream().allMatch(test -> test.status() == TestExecutionResult.Status.NOT_EXECUTED));
        verify(executionSession, never()).execute(any());
        verify(executionSession).close();
    }

    @Test
    @DisplayName("환경 장애 시 남은 테스트를 실행하지 않습니다.")
    void environmentErrorStopsRemainingTests() throws Exception {
        // given
        when(dockerContainerManager.open(executionRequest)).thenReturn(executionSession);
        when(executionSession.prepare()).thenReturn(prepared());
        when(executionSession.execute(executionRequest.tests().getFirst())).thenReturn(result("first", TestExecutionResult.Status.ENVIRONMENT_ERROR));

        // when
        ExecutionResult execution = codeExecutionService.execute(executionRequest, result -> {});

        // then
        assertEquals(TestExecutionResult.Status.NOT_EXECUTED, execution.tests().getLast().status());
        verify(executionSession, never()).execute(executionRequest.tests().getLast());
        verify(executionSession).close();
    }

    @Test
    @DisplayName("정리 실패가 발생해도 원래 콜백 오류를 보존합니다.")
    void callbackFailurePreservesOriginalErrorWhenCleanupAlsoFails() throws Exception {
        // given
        when(dockerContainerManager.open(executionRequest)).thenReturn(executionSession);
        when(executionSession.prepare()).thenReturn(prepared());
        when(executionSession.execute(any())).thenReturn(result("first", TestExecutionResult.Status.COMPLETED));
        IllegalStateException original = new IllegalStateException("result storage failed");
        IOException cleanup = new IOException("cleanup failed");
        doThrow(cleanup).when(executionSession).close();

        // when
        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> codeExecutionService.execute(executionRequest, result -> {
                    throw original;
                }));

        // then
        assertSame(original, thrown);
        assertArrayEquals(new Throwable[]{cleanup}, thrown.getSuppressed());
        verify(executionSession).close();
    }

    @Test
    @DisplayName("중단된 세션을 정리하고 중단 상태를 보존합니다.")
    void interruptionClosesSessionAndPreservesInterruptFlag() throws Exception {
        // given
        when(dockerContainerManager.open(executionRequest)).thenReturn(executionSession);
        when(executionSession.prepare()).thenThrow(new InterruptedException("cancelled"));
        try {
            assertThrows(InterruptedException.class, () -> codeExecutionService.execute(executionRequest, result -> {}));
            assertTrue(Thread.currentThread().isInterrupted());
            verify(executionSession).close();
        } finally {
            Thread.interrupted();
        }
    }

    /**
     * 준비에 성공한 실행 결과 구성
     * @return 성공 상태의 준비 결과
     */
    private PreparationResult prepared() {
        return new PreparationResult(PreparationResult.Status.SUCCEEDED, "", "", 0, "");
    }

    /**
     * 지정한 상태의 테스트 실행 결과 구성
     * @param id 테스트 ID
     * @param status 구성할 테스트 실행 상태
     * @return 테스트 실행 결과
     */
    private TestExecutionResult result(String id, TestExecutionResult.Status status) {
        return new TestExecutionResult(id, status, "", "", 0, 1L, "");
    }
}
