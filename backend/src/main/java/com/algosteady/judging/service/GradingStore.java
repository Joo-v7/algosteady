package com.algosteady.judging.service;

import com.algosteady.judging.domain.CriterionProgress;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.domain.ExecutionTestResult;
import com.algosteady.judging.domain.GradingPassedEvent;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.repository.ExecutionTestResultRepository;
import com.algosteady.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 채점 종료 후 제출 원본과 테스트 결과, 일일 학습 완료를 한 번에 저장
 *
 * @author Joo
 * @since 2026.12
 */
@Service
@RequiredArgsConstructor
public class GradingStore {

    private final MemberRepository memberRepository;
    private final ExecutionJobRepository executionJobRepository;
    private final ExecutionTestResultRepository executionTestResultRepository;
    private final ApplicationEventPublisher applicationEventPublisher;

    /**
     * 탈퇴가 먼저 완료된 경우 회원의 제출을 다시 생성하지 않음
     * @param job 종료한 채점 작업
     * @param results 채점 중 수집한 결과
     * @param snapshot 정상적으로 준비된 제출의 콘텐츠, 준비 실패 시 null
     */
    @Transactional
    public void save(ExecutionJob job, List<ExecutionTestResult> results, JsonNode snapshot) {
        // 채점 중 탈퇴가 끝난 회원의 제출은 저장하지 않음
        if (memberRepository.findByIdForUpdate(job.getMemberId()).isEmpty()) {
            return;
        }

        executionJobRepository.save(job);
        executionTestResultRepository.saveAll(results);

        if (job.getStatus() != ExecutionJob.Status.COMPLETED || snapshot == null) {
            return;
        }

        // 모든 기준을 통과한 경우에만 일일 학습 완료 여부 확인
        JsonNode tests = snapshot.path("sources").path(job.getLanguage()).path("tests");
        JsonNode criteria = snapshot.path("exercise").path("criteria");
        Set<String> passedTestIds = results.stream()
                .filter(ExecutionTestResult::isPassed)
                .map(ExecutionTestResult::getTestId)
                .collect(Collectors.toSet());

        if (criteria.isEmpty()) {
            return;
        }

        for (JsonNode criterion : criteria) {
            CriterionProgress progress = CriterionProgress.calculate(criterion.path("id").asString(), tests, passedTestIds);
            if (!progress.isPassed()) {
                return;
            }
        }

        applicationEventPublisher.publishEvent(new GradingPassedEvent(job.getId(), job.getMemberId(), job.getExerciseId(), job.getSubmittedAt(), job.getCompletedAt()));
    }
}
