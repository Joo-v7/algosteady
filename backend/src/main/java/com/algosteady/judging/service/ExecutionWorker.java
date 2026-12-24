package com.algosteady.judging.service;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.domain.ExecutionTestResult;
import com.algosteady.judging.domain.TestVerdict;
import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import com.algosteady.judging.runner.service.CodeExecutionService;
import com.algosteady.judging.runner.service.ExecutionPool;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.RejectedExecutionException;

/**
 * 공용 작업자 풀에 제출을 등록하고 저장 전까지 본인에게 채점 진행 상황 제공
 *
 * @author Joo
 * @since 2026.10
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutionWorker {

    private final ExecutionPool pool;
    private final ExerciseService exerciseService;
    private final CodeExecutionService codeExecutionService;
    private final JsonMapper jsonMapper;
    private final GradingStore gradingStore;

    private final Map<UUID, Progress> active = new ConcurrentHashMap<>();

    /** DB 저장 전에 조회할 수 있는 접수 정보와 테스트별 결과 */
    record Progress(ExecutionJob job, List<ExecutionTestResult> results) {
    }

    Progress findProgress(UUID jobId, UUID memberId) {
        Progress progress = active.get(jobId);
        if (progress == null || !progress.job().getMemberId().equals(memberId)) {
            return null;
        }

        return new Progress(progress.job(), List.copyOf(progress.results()));
    }

    /**
     * 본인의 제출 원본과 진행 정보는 큐 등록부터 저장 완료까지만 메모리에 유지
     * @param job 검증을 마친 제출
     */
    public void enqueue(ExecutionJob job) {
        // 작업자가 즉시 실행될 수 있어 큐에 넣기 전에 대기 상태 등록
        active.put(job.getId(), new Progress(job.progressCopy(), List.of()));
        try {
            pool.submitGrading(() -> process(job));
        } catch (RejectedExecutionException exception) {
            active.remove(job.getId());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "제출 요청이 많습니다. 잠시 후 다시 시도해 주세요.", exception);
        }
    }

    private void process(ExecutionJob job) {
        try {
            job.markRunning();
            List<ExecutionTestResult> results = new CopyOnWriteArrayList<>();
            active.put(job.getId(), new Progress(job.progressCopy(), results));

            JsonNode snapshot = grade(job, results);
            gradingStore.save(job, results, snapshot);
        } catch (RuntimeException exception) {
            log.error("채점 결과 저장 실패: {}", job.getId(), exception);
        } finally {
            // 저장 시도가 끝난 뒤에만 진행 상태 제거
            active.remove(job.getId());
        }
    }

    private JsonNode grade(ExecutionJob job, List<ExecutionTestResult> results) {
        try {
            // 제출 시점의 버전과 언어로 테스트 순서와 기대값 고정
            JsonNode snapshot = exerciseService.findSnapshot(job.getExerciseId(), job.getContentVersion(), job.getLanguage());
            JsonNode source = snapshot.path("sources").path(job.getLanguage());
            Map<String, JsonNode> expectedByTestId = new HashMap<>();
            List<TestInput> inputs = new ArrayList<>();

            for (JsonNode test : source.path("tests")) {
                String testId = test.path("id").asString();
                inputs.add(new TestInput(testId, test.path("input").asString()));
                expectedByTestId.put(testId, test.path("expected"));
            }

            // 테스트가 끝날 때마다 조회 가능한 결과를 추가
            ExecutionRequest request = new ExecutionRequest(LanguageSpec.fromId(job.getLanguage()), job.getCode(), source.path("harness").asString(), inputs);
            ExecutionResult result = codeExecutionService.execute(request, test -> {
                boolean passed = TestVerdict.matches(test, expectedByTestId.get(test.testId()));
                results.add(ExecutionTestResult.create(job.getId(), test.testId(), jsonMapper.writeValueAsString(test), passed));
            });

            // 컴파일 실패와 오답은 채점 완료, 실행 환경 장애는 작업 실패
            boolean environmentError = result.preparation().status() == PreparationResult.Status.ENVIRONMENT_ERROR
                    || result.tests().stream()
                            .anyMatch(test -> test.status() == TestExecutionResult.Status.ENVIRONMENT_ERROR);
            job.complete(jsonMapper.writeValueAsString(result.preparation()), environmentError);
            return result.preparation().status() == PreparationResult.Status.SUCCEEDED ? snapshot : null;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            job.markFailed("서버 종료로 실행이 중단되었습니다.");
        } catch (Exception exception) {
            log.error("채점 작업 처리 중 오류: {}", job.getId(), exception);
            job.markFailed("실행 환경 또는 서버 장애로 작업이 중단되었습니다.");
        }
        return null;
    }
}
