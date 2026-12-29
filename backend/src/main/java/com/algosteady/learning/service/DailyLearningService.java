package com.algosteady.learning.service;

import com.algosteady.exercise.dto.response.ExerciseSummaryResponseDto;
import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.GradingPassedEvent;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.repository.LearningSubmission;
import com.algosteady.learning.domain.DailyLearning;
import com.algosteady.learning.dto.response.DailyLearningResponseDto;
import com.algosteady.learning.dto.response.LearningHistoryDayResponseDto;
import com.algosteady.learning.dto.response.LearningHistoryResponseDto;
import com.algosteady.learning.repository.DailyLearningCompletionRepository;
import com.algosteady.learning.repository.DailyLearningRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * 오늘의 학습 배정 및 회원별 완료·기록 관리
 *
 * @author Joo
 * @since 2026.11
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DailyLearningService {

    private final DailyLearningRepository dailyLearningRepository;
    private final DailyLearningCompletionRepository dailyLearningCompletionRepository;
    private final ExerciseService exerciseService;
    private final ExecutionJobRepository executionJobRepository;

    /**
     * 날짜별 공통 학습을 최초 한 번 배정
     * @param learningDate 배정할 학습 날짜
     * @return 기존 또는 새로 저장한 배정
     */
    @Transactional
    public DailyLearning assign(LocalDate learningDate) {
        Optional<DailyLearning> existing = dailyLearningRepository.findById(learningDate);
        if (existing.isPresent()) {
            return existing.get();
        }

        List<String> exerciseIds = exerciseService.findAll().stream()
                .map(ExerciseSummaryResponseDto::getId)
                .toList();
        if (exerciseIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "등록된 학습이 없습니다.");
        }

        // 동시에 배정한 요청이 있으면 먼저 저장된 과제를 사용
        String exerciseId = DailyLearning.selectExerciseId(learningDate, exerciseIds);
        dailyLearningRepository.assign(learningDate, exerciseId);
        return dailyLearningRepository.findById(learningDate).orElseThrow();
    }

    /**
     * 채점 상태와 같은 트랜잭션에서 접수 날짜의 오늘의 학습 완료 저장
     * @param event 전체 채점 기준을 통과한 회원 작업
     */
    @EventListener
    @Transactional
    public void recordCompletion(GradingPassedEvent event) {
        // 제출 접수 시각으로 학습 날짜 결정
        LocalDate learningDate = DailyLearning.learningDateAt(event.acceptedAt());
        Optional<DailyLearning> dailyLearning = dailyLearningRepository.findById(learningDate);
        if (dailyLearning.isEmpty() || !dailyLearning.get().getExerciseId().equals(event.exerciseId())) {
            return;
        }

        dailyLearningCompletionRepository.complete(event.memberId(), learningDate, event.jobId(), event.completedAt());
    }

    /**
     * 서버 학습 날짜 기준 현황과 선택 연도의 완료 기록 조회
     * @param memberId 인증된 회원 ID
     * @param year 조회 연도, 생략하면 현재 학습 연도
     * @return 누적·연속 완료 일수와 날짜별 최초 통과 제출
     */
    public LearningHistoryResponseDto findHistory(UUID memberId, Integer year) {
        if (memberId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        LocalDate today = DailyLearning.learningDateAt(Instant.now());
        int selectedYear = year == null ? today.getYear() : year;
        if (selectedYear < 1 || selectedYear > today.getYear()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "조회할 학습 연도를 확인해 주세요.");
        }

        // 지정 과제 완료와 전체 학습 활동은 별도 집계
        boolean completedToday = dailyLearningCompletionRepository.findByMemberIdAndLearningDate(memberId, today).isPresent();
        Instant end = DailyLearning.startOfLearningDate(today.plusDays(1));
        List<LearningSubmission> submissions = executionJobRepository.findLearningSubmissions(memberId, end);
        Map<LocalDate, Set<String>> solvedByDate = new TreeMap<>(Comparator.reverseOrder());
        Map<LocalDate, UUID> firstPassByDate = new HashMap<>();
        Set<String> solvedExercises = new HashSet<>();
        for (LearningSubmission submission : submissions) {
            LocalDate date = DailyLearning.learningDateAt(submission.getSubmittedAt());
            Set<String> solved = solvedByDate.computeIfAbsent(date, key -> new HashSet<>());
            if (submission.getPassed()) {
                solved.add(submission.getExerciseId());
                solvedExercises.add(submission.getExerciseId());
                firstPassByDate.putIfAbsent(date, submission.getId());
            }
        }

        // 오늘 아직 정답이 없으면 어제까지의 연속 기록 유지
        LocalDate expectedDate = firstPassByDate.containsKey(today) ? today : today.minusDays(1);
        int currentStreak = 0;
        while (firstPassByDate.containsKey(expectedDate)) {
            currentStreak++;
            expectedDate = expectedDate.minusDays(1);
        }

        // 전체 학습일 중 선택한 연도의 달력만 반환
        List<LearningHistoryDayResponseDto> days = new ArrayList<>();
        List<LocalDate> attemptedDates = new ArrayList<>();
        for (Map.Entry<LocalDate, Set<String>> entry : solvedByDate.entrySet()) {
            LocalDate date = entry.getKey();
            if (date.getYear() != selectedYear) {
                continue;
            }
            if (entry.getValue().isEmpty()) {
                attemptedDates.add(date);
                continue;
            }
            days.add(LearningHistoryDayResponseDto.builder()
                    .learningDate(date)
                    .submissionId(firstPassByDate.get(date))
                    .solvedCount(entry.getValue().size())
                    .build());
        }

        return LearningHistoryResponseDto.builder()
                .learningDate(today)
                .completedToday(completedToday)
                .currentStreak(currentStreak)
                .totalCompletedDays(firstPassByDate.size())
                .totalSolvedExercises(solvedExercises.size())
                .year(selectedYear)
                .days(days)
                .attemptedDates(attemptedDates)
                .build();
    }

    /**
     * 서버의 오전 6시 기준 날짜로 최초 배정 생성 및 완료 조회
     * @param memberId 인증된 회원 ID, 비로그인은 null
     * @return 오늘의 학습과 현재 회원의 완료 여부
     */
    @Transactional
    public DailyLearningResponseDto findToday(UUID memberId) {
        LocalDate learningDate = DailyLearning.learningDateAt(Instant.now());
        DailyLearning dailyLearning = assign(learningDate);

        boolean completed = false;
        boolean attempted = false;
        if (memberId != null) {
            Instant start = DailyLearning.startOfLearningDate(learningDate);
            Instant end = DailyLearning.startOfLearningDate(learningDate.plusDays(1));

            completed = dailyLearningCompletionRepository.findByMemberIdAndLearningDate(memberId, learningDate).isPresent();
            attempted = executionJobRepository.existsByMemberIdAndExerciseIdAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(memberId, dailyLearning.getExerciseId(), start, end);
        }

        return DailyLearningResponseDto.builder()
                .learningDate(learningDate)
                .exerciseId(dailyLearning.getExerciseId())
                .completed(completed)
                .attempted(attempted)
                .build();
    }
}
