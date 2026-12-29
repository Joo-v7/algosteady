package com.algosteady.submission.service;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.dto.response.JobSummaryResponseDto;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.service.ExecutionWorker;
import com.algosteady.judging.service.JudgingService;
import com.algosteady.learning.domain.DailyLearning;
import com.algosteady.learning.service.DailyLearningService;
import com.algosteady.member.repository.MemberRepository;
import com.algosteady.submission.dto.request.SubmissionRequestDto;
import com.algosteady.submission.dto.response.SubmissionDetailsResponseDto;
import com.algosteady.submission.dto.response.SubmissionPageResponseDto;
import com.algosteady.submission.dto.response.SubmissionResponseDto;
import com.algosteady.submission.dto.response.SubmissionSummaryResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 제출 접수 및 제출 기록 조회
 *
 * @author Joo
 * @since 2026.11
 */
@Service
@RequiredArgsConstructor
public class SubmissionService {

    private final ExecutionJobRepository executionJobRepository;
    private final JudgingService judgingService;
    private final DailyLearningService dailyLearningService;
    private final MemberRepository memberRepository;
    private final ExerciseService exerciseService;
    private final ExecutionWorker executionWorker;

    /**
     * 매 요청마다 제출 원본을 포함한 새 채점 작업 생성
     * @param memberId 인증된 세션의 회원 ID
     * @param request 채점할 코드와 실습·언어 정보
     * @return 등록된 제출 ID와 채점 작업 ID
     */
    public SubmissionResponseDto register(UUID memberId, SubmissionRequestDto request) {
        if (memberId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        if (!memberRepository.existsById(memberId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "다시 로그인해 주세요.");
        }

        exerciseService.findSnapshot(request.getExerciseId(), request.getContentVersion(), request.getLanguage());

        // 대기 중 오전 6시가 지나도 학습 완료는 접수 날짜 기준으로 기록
        Instant acceptedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        dailyLearningService.assign(DailyLearning.learningDateAt(acceptedAt));

        // 접수 시점에는 메모리에만 등록하고 채점이 끝나면 저장
        ExecutionJob job = ExecutionJob.createGrading(memberId, request.getExerciseId(), request.getContentVersion(), request.getLanguage(), request.getCode(), acceptedAt);
        executionWorker.enqueue(job);

        return SubmissionResponseDto.from(job.getId());
    }

    /**
     * 과제 또는 학습 날짜로 본인의 제출을 최신순 조회
     * @param memberId 인증된 세션의 회원 ID
     * @param exerciseId 과제별 조회 대상 ID
     * @param learningDate 날짜별 조회 대상 학습일
     * @param language 과제별 언어 필터, 생략하면 전체
     * @param page 0부터 시작하는 페이지 번호
     * @param size 한 페이지에 조회할 제출 수
     * @return 제출별 작업 요약과 페이지 정보
     */
    @Transactional(readOnly = true)
    public SubmissionPageResponseDto findAll(UUID memberId, String exerciseId, LocalDate learningDate, String language, int page, int size) {
        if (memberId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        if (page < 0 || size < 1 || size > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지는 0 이상, 한 페이지의 건수는 1~20이어야 합니다.");
        }

        // 회원 범위를 고정하고 과제·학습일 중 하나의 조건만 적용
        Specification<ExecutionJob> filter = (root, query, builder) -> builder.equal(root.get("memberId"), memberId);
        if (learningDate != null) {
            if (exerciseId != null || language != null || learningDate.getYear() < 1 || learningDate.isAfter(DailyLearning.learningDateAt(Instant.now()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조회할 학습 날짜를 확인해 주세요.");
            }

            Instant start = DailyLearning.startOfLearningDate(learningDate);
            Instant end = DailyLearning.startOfLearningDate(learningDate.plusDays(1));
            filter = filter.and((root, query, builder) -> builder.and(
                    builder.greaterThanOrEqualTo(root.get("submittedAt"), start),
                    builder.lessThan(root.get("submittedAt"), end)));
        } else {
            if (exerciseId == null || exerciseId.isBlank() || (language != null && !"c".equals(language) && !"python".equals(language))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "실습 ID와 지원 언어를 확인해 주세요.");
            }
            filter = filter.and((root, query, builder) -> builder.equal(root.get("exerciseId"), exerciseId));
            if (language != null) {
                filter = filter.and((root, query, builder) -> builder.equal(root.get("language"), language));
            }
        }

        // JPA가 처리할 수 없는 시작 위치도 마지막 페이지를 넘긴 요청처럼 응답
        PageRequest pageRequest = PageRequest.of(page, size, Sort.Direction.DESC, "submittedAt", "id");
        Page<ExecutionJob> submissionPage;
        if (pageRequest.getOffset() > Integer.MAX_VALUE) {
            submissionPage = new PageImpl<>(List.of(), pageRequest, executionJobRepository.count(filter));
        } else {
            submissionPage = executionJobRepository.findAll(filter, pageRequest);
        }

        // 현재 페이지에 포함된 제출만 한 번에 집계
        List<ExecutionJob> submissions = submissionPage.getContent();
        Map<UUID, JobSummaryResponseDto> summaries = judgingService.summarize(submissions);
        List<SubmissionSummaryResponseDto> content = submissions.stream()
                .map(submission -> SubmissionSummaryResponseDto.from(submission, summaries.get(submission.getId())))
                .toList();

        return SubmissionPageResponseDto.builder()
                .content(content)
                .page(submissionPage.getNumber())
                .size(submissionPage.getSize())
                .totalElements(submissionPage.getTotalElements())
                .totalPages(submissionPage.getTotalPages())
                .build();
    }

    /**
     * 제출 원본과 해당 작업의 상세 결과 조회
     * @param memberId 인증된 세션의 회원 ID
     * @param submissionId 조회할 제출 ID
     * @return 제출 원본과 연결된 채점 결과
     */
    @Transactional(readOnly = true)
    public SubmissionDetailsResponseDto findById(UUID memberId, UUID submissionId) {
        if (memberId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        ExecutionJob submission = executionJobRepository.findByIdAndMemberId(submissionId, memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "제출 기록을 찾을 수 없습니다."));

        return SubmissionDetailsResponseDto.from(submission, judgingService.findStoredResult(submission));
    }
}
