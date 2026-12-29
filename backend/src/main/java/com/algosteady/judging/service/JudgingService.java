package com.algosteady.judging.service;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.CriterionProgress;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.domain.ExecutionTestResult;
import com.algosteady.judging.dto.response.CriterionResultResponseDto;
import com.algosteady.judging.dto.response.JobResponseDto;
import com.algosteady.judging.dto.response.JobSummaryResponseDto;
import com.algosteady.judging.dto.response.TestResultResponseDto;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.repository.ExecutionTestResultRepository;
import com.algosteady.judging.repository.ExecutionTestSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 제출 진행 상황 및 채점 결과 조회
 *
 * @author Joo
 * @since 2026.11
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class JudgingService {

    private final ExecutionJobRepository executionJobRepository;
    private final ExecutionTestResultRepository executionTestResultRepository;
    private final ExerciseService exerciseService;
    private final JsonMapper jsonMapper;
    private final ExecutionWorker executionWorker;

    /**
     * 작업 상태와 해당 콘텐츠 버전의 기대값 반환
     * @param jobId 채점 작업 ID
     * @param memberId 인증된 회원 ID, 비로그인은 null
     * @return 작업 상태와 테스트·기준별 판정 결과
     */
    public JobResponseDto findById(UUID jobId, UUID memberId) {
        if (memberId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        // 커밋 전에는 작업자가 공개한 진행 상황을 조회
        ExecutionWorker.Progress active = executionWorker.findProgress(jobId, memberId);
        if (active != null) {
            return buildResult(active.job(), active.results());
        }

        ExecutionJob job = executionJobRepository.findByIdAndMemberId(jobId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "채점 작업을 찾을 수 없습니다."));

        return findStoredResult(job);
    }

    public JobResponseDto findStoredResult(ExecutionJob submission) {
        List<ExecutionTestResult> results = executionTestResultRepository.findAllByJobId(submission.getId());

        return buildResult(submission, results);
    }

    private JobResponseDto buildResult(ExecutionJob job, List<ExecutionTestResult> results) {
        JsonNode snapshot = exerciseService.findSnapshot(job.getExerciseId(), job.getContentVersion(), job.getLanguage());
        JsonNode selectedTests = snapshot.path("sources").path(job.getLanguage()).path("tests");

        Map<String, ExecutionTestResult> resultsByTestId = results.stream()
                .collect(Collectors.toMap(ExecutionTestResult::getTestId, Function.identity()));
        Set<String> passedTestIds = new HashSet<>();
        Map<String, List<TestResultResponseDto>> testsByCriterion = new HashMap<>();
        List<TestResultResponseDto> tests = new ArrayList<>();
        String pendingCriterionId = null;

        // 제출 당시의 테스트 순서를 유지하고 첫 미처리 기준을 표시
        for (JsonNode test : selectedTests) {
            ExecutionTestResult result = resultsByTestId.get(test.path("id").asString());

            if (result == null) {
                if (pendingCriterionId == null) {
                    pendingCriterionId = test.path("criterionId").asString();
                }
                continue;
            }

            if (result.isPassed()) {
                passedTestIds.add(result.getTestId());
            }

            TestResultResponseDto testResult = TestResultResponseDto.builder()
                    .testId(result.getTestId())
                    .criterionId(test.path("criterionId").asString())
                    .description(test.path("description").asString())
                    .input(test.path("input").asString())
                    .expected(test.path("expected"))
                    .actual(jsonMapper.readTree(result.getResult()))
                    .passed(result.isPassed())
                    .build();
            tests.add(testResult);
            testsByCriterion.computeIfAbsent(testResult.getCriterionId(), id -> new ArrayList<>()).add(testResult);
        }

        List<CriterionResultResponseDto> criteria = new ArrayList<>();
        for (JsonNode criterion : snapshot.path("exercise").path("criteria")) {
            String criterionId = criterion.path("id").asString();
            CriterionProgress progress = CriterionProgress.calculate(criterionId, selectedTests, passedTestIds);
            List<TestResultResponseDto> processed = testsByCriterion.getOrDefault(criterionId, List.of());
            boolean current = criterionId.equals(pendingCriterionId);

            criteria.add(CriterionResultResponseDto.builder()
                    .criterionId(criterionId)
                    .title(criterion.path("title").asString())
                    .description(criterion.path("description").asString())
                    .status(criterionStatus(job.getStatus(), progress, processed, current))
                    .totalTests(progress.testIds().size())
                    .completedTests(processed.size())
                    .passedTests(progress.passedTests())
                    .build());
        }

        JsonNode preparation = null;
        if (job.getPreparation() != null) {
            preparation = jsonMapper.readTree(job.getPreparation());
        }

        return JobResponseDto.builder()
                .jobId(job.getId())
                .exerciseId(job.getExerciseId())
                .exerciseTitle(snapshot.path("exercise").path("title").asString())
                .contentVersion(job.getContentVersion())
                .language(job.getLanguage())
                .code(job.getCode())
                .kind("GRADING")
                .status(job.getStatus().name())
                .queuedAt(job.getSubmittedAt())
                .startedAt(job.getStartedAt())
                .completedAt(job.getCompletedAt())
                .preparation(preparation)
                .tests(tests)
                .criteria(criteria)
                .message(job.getMessage())
                .build();
    }

    private String criterionStatus(ExecutionJob.Status jobStatus, CriterionProgress progress, List<TestResultResponseDto> processed, boolean current) {
        // 이후 테스트가 중단돼도 앞에서 확인한 오답은 유지
        boolean unavailable = false;
        for (TestResultResponseDto test : processed) {
            String status = test.getActual().path("status").asString();
            if (status.equals("NOT_EXECUTED") || status.equals("ENVIRONMENT_ERROR")) {
                unavailable = true;
            } else if (!test.isPassed()) {
                return "FAILED";
            }
        }

        if (progress.isPassed()) {
            return "PASSED";
        }
        if (unavailable || jobStatus == ExecutionJob.Status.FAILED || jobStatus == ExecutionJob.Status.COMPLETED) {
            return "UNAVAILABLE";
        }
        if (jobStatus == ExecutionJob.Status.RUNNING && current) {
            return "RUNNING";
        }
        return "PENDING";
    }

    /**
     * 기록 목록의 작업 상태·통과 기준 일괄 조회 (실행 출력 제외)
     * @param submissions 본인 확인을 마친 제출 목록
     * @return 작업 ID별 상태와 통과 기준 수
     */
    public Map<UUID, JobSummaryResponseDto> summarize(List<ExecutionJob> submissions) {
        if (submissions.isEmpty()) {
            return Map.of();
        }

        // 목록에는 출력 전문이 필요 없으므로 통과 여부만 일괄 조회
        List<UUID> jobIds = submissions.stream()
                .map(ExecutionJob::getId)
                .toList();
        List<ExecutionTestSummary> testSummaries = executionTestResultRepository.findSummariesByJobIds(jobIds);
        Map<UUID, Set<String>> passedTestIdsByJobId = new HashMap<>();
        for (ExecutionTestSummary testSummary : testSummaries) {
            if (!testSummary.getPassed()) {
                continue;
            }
            passedTestIdsByJobId.computeIfAbsent(testSummary.getJobId(), id -> new HashSet<>())
                    .add(testSummary.getTestId());
        }

        Map<List<String>, JsonNode> snapshotsByContentKey = new HashMap<>();
        Map<UUID, JobSummaryResponseDto> summaries = new HashMap<>();

        // 같은 버전과 언어의 제출은 한 번 읽은 채점 기준을 재사용
        for (ExecutionJob job : submissions) {
            List<String> contentKey = List.of(job.getExerciseId(), job.getContentVersion(), job.getLanguage());
            JsonNode snapshot = snapshotsByContentKey.get(contentKey);

            if (snapshot == null) {
                snapshot = exerciseService.findSnapshot(job.getExerciseId(), job.getContentVersion(), job.getLanguage());
                snapshotsByContentKey.put(contentKey, snapshot);
            }

            Set<String> passedTestIds = passedTestIdsByJobId.getOrDefault(job.getId(), Set.of());
            JsonNode criteria = snapshot.path("exercise").path("criteria");
            JsonNode tests = snapshot.path("sources").path(job.getLanguage()).path("tests");
            int passedCriteria = 0;

            for (JsonNode criterion : criteria) {
                CriterionProgress progress = CriterionProgress.calculate(criterion.path("id").asString(), tests, passedTestIds);
                if (progress.isPassed()) {
                    passedCriteria++;
                }
            }

            // 목록에는 준비 단계의 상태만 포함하고 진단 출력은 상세에서 조회
            String preparationStatus = null;
            if (job.getPreparation() != null) {
                preparationStatus = jsonMapper.readTree(job.getPreparation()).path("status").asString(null);
            }
            summaries.put(job.getId(), JobSummaryResponseDto.builder()
                    .jobId(job.getId())
                    .status(job.getStatus().name())
                    .exerciseTitle(snapshot.path("exercise").path("title").asString())
                    .preparationStatus(preparationStatus)
                    .passedCriteria(passedCriteria)
                    .totalCriteria(criteria.size())
                    .build());
        }

        return summaries;
    }
}
