package com.algosteady.learning;

import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.domain.ExecutionTestResult;
import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.learning.repository.DailyLearningCompletionRepository;
import com.algosteady.learning.repository.DailyLearningRepository;
import com.algosteady.member.service.MemberService;
import com.algosteady.support.PostgresTest;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 PostgreSQL 기반 학습 현황·연도별 기록·회원 격리 검증
 *
 * @author Joo
 * @since 2026.11
 */
@PostgresTest
class LearningHistoryPostgresTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DailyLearningRepository dailyLearningRepository;

    @Autowired
    private DailyLearningCompletionRepository dailyLearningCompletionRepository;

    @Autowired
    private ExecutionJobRepository executionJobRepository;

    @Autowired
    private MemberService memberService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private EntityManager entityManager;

    private MockMvc mockMvc;
    private UUID memberId;
    private String factorialVersion;
    private String powerVersion;
    private UUID otherMemberId;
    private final Instant now = Instant.parse("2028-01-02T21:00:00Z");

    @BeforeEach
    void setUp() {
        factorialVersion = exerciseService.findDetails("recursion-factorial", "c").getVersion();
        powerVersion = exerciseService.findDetails("recursion-power", "c").getVersion();
        memberId = memberService.login("test", UUID.randomUUID().toString(), "history@example.com", "학습 기록 회원").getId();
        otherMemberId = memberService.login("test", UUID.randomUUID().toString(), "other@example.com", "다른 회원").getId();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("완료 이력이 없으면 현황은 0이고 날짜 목록은 비어 있습니다.")
    void findHistory_success_withNoCompletions() throws Exception {
        // when / then
        findHistory(now, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learningDate").value("2028-01-03"))
                .andExpect(jsonPath("$.completedToday").value(false))
                .andExpect(jsonPath("$.currentStreak").value(0))
                .andExpect(jsonPath("$.totalCompletedDays").value(0))
                .andExpect(jsonPath("$.days").isEmpty());
    }

    @Test
    @DisplayName("지정 과제 외의 정답도 학습일로 세고 언어별 재통과와 이후 오답은 한 문제로 집계합니다.")
    void findHistory_success_withGeneralPractice() throws Exception {
        // given
        dailyLearningRepository.assign(LocalDate.of(2028, 1, 3), "recursion-factorial");
        savePass(memberId, "recursion-power", powerVersion, "python", now);
        savePass(memberId, "recursion-power", powerVersion, "c", now.plusSeconds(1));
        for (Instant submittedAt : List.of(now.minusSeconds(1), now.plusSeconds(2))) {
            ExecutionJob attempt = ExecutionJob.createGrading(memberId, "recursion-power", powerVersion, "c", "wrong", submittedAt);
            attempt.complete("{}", false);
            executionJobRepository.save(attempt);
        }
        entityManager.flush();
        entityManager.clear();

        // when / then
        findHistory(now.plusSeconds(3), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedToday").value(false))
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.totalCompletedDays").value(1))
                .andExpect(jsonPath("$.totalSolvedExercises").value(1))
                .andExpect(jsonPath("$.days.length()").value(1))
                .andExpect(jsonPath("$.days[0].learningDate").value("2028-01-03"))
                .andExpect(jsonPath("$.days[0].solvedCount").value(1))
                .andExpect(jsonPath("$.attemptedDates.length()").value(1))
                .andExpect(jsonPath("$.attemptedDates[0]").value("2028-01-02"));
    }

    @Test
    @DisplayName("연속 일수는 연말을 넘어 계산하고 선택 연도의 본인 제출만 연결합니다.")
    void findHistory_success_withYearBoundaryAndMemberIsolation() throws Exception {
        // given
        UUID latestSubmission = saveCompletion(memberId, LocalDate.of(2028, 1, 2));
        saveCompletion(memberId, LocalDate.of(2028, 1, 1));
        saveCompletion(memberId, LocalDate.of(2027, 12, 31));
        saveCompletion(memberId, LocalDate.of(2027, 12, 29));
        saveCompletion(otherMemberId, LocalDate.of(2028, 1, 3));
        entityManager.flush();
        entityManager.clear();

        // when / then
        findHistory(now, "?year=2028")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedToday").value(false))
                .andExpect(jsonPath("$.currentStreak").value(3))
                .andExpect(jsonPath("$.totalCompletedDays").value(4))
                .andExpect(jsonPath("$.days.length()").value(2))
                .andExpect(jsonPath("$.days[0].learningDate").value("2028-01-02"))
                .andExpect(jsonPath("$.days[0].submissionId").value(latestSubmission.toString()));
        findHistory(now, "?year=2027")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(3))
                .andExpect(jsonPath("$.totalCompletedDays").value(4))
                .andExpect(jsonPath("$.days.length()").value(2));
    }

    @ParameterizedTest
    @CsvSource({"2028-01-02T20:59:59.999999Z,2028-01-02,true,1", "2028-01-02T21:00:00Z,2028-01-03,false,1", "2028-01-03T21:00:00Z,2028-01-04,false,0"})
    @DisplayName("오전 6시 전후로 오늘 완료와 연속 일수의 유효 기간을 구분합니다.")
    void findHistory_success_withLearningDateBoundary(String timestamp, String date, boolean completed, int streak) throws Exception {
        // given
        saveCompletion(memberId, LocalDate.of(2028, 1, 2));

        // when / then
        findHistory(Instant.parse(timestamp), "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.learningDate").value(date))
                .andExpect(jsonPath("$.completedToday").value(completed))
                .andExpect(jsonPath("$.currentStreak").value(streak));
    }

    @Test
    @DisplayName("윤년 완료 날짜를 보존하고 미래 날짜를 현황에서 제외합니다.")
    void findHistory_success_withLeapDayAndFutureRecord() throws Exception {
        // given
        saveCompletion(memberId, LocalDate.of(2028, 2, 29));
        saveCompletion(memberId, LocalDate.of(2028, 3, 2));

        // when / then
        findHistory(Instant.parse("2028-02-29T21:00:00Z"), "?year=2028")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(1))
                .andExpect(jsonPath("$.totalCompletedDays").value(1))
                .andExpect(jsonPath("$.days[0].learningDate").value("2028-02-29"));
    }

    @ParameterizedTest
    @CsvSource({"0", "2029", "not-a-year"})
    @DisplayName("유효하지 않은 연도는 400으로 거절합니다.")
    void findHistory_fail_withInvalidYear(String year) throws Exception {
        // when / then
        findHistory(now, "?year=" + year).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("로그인하지 않은 학습 기록 조회는 401로 거절합니다.")
    void findHistory_fail_withoutLogin() throws Exception {
        // when / then
        mockMvc.perform(get("/api/learning/history")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({"-1,false", "0,true", "86399,true", "86400,false"})
    @DisplayName("오늘의 학습 제출 여부는 오전 6시 이상 다음 날 오전 6시 미만으로 구분합니다.")
    void findToday_success_withSubmissionBoundaries(long offsetSeconds, boolean attempted) throws Exception {
        // given
        LocalDate date = LocalDate.of(2028, 1, 3);
        dailyLearningRepository.assign(date, "recursion-factorial");
        Instant acceptedAt = now.plusSeconds(offsetSeconds);
        ExecutionJob job = ExecutionJob.createGrading(memberId, "recursion-factorial", factorialVersion, "c", "code", acceptedAt);
        job.complete("{}", false);
        executionJobRepository.save(job);

        entityManager.flush();
        entityManager.clear();
        DefaultOAuth2User user = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of("member_id", memberId.toString()), "member_id");

        // when / then
        try (MockedStatic<Instant> clock = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS)) {
            clock.when(Instant::now).thenReturn(now);
            mockMvc.perform(get("/api/learning/today").with(oauth2Login().oauth2User(user)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.attempted").value(attempted))
                    .andExpect(jsonPath("$.completed").value(false));
            mockMvc.perform(get("/api/learning/today"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.attempted").value(false));
        }
    }

    @Test
    @DisplayName("다른 과제·다른 회원의 제출은 본인의 진행 상태를 만들지 않습니다.")
    void findToday_success_excludesUnrelatedAttempts() throws Exception {
        // given
        dailyLearningRepository.assign(LocalDate.of(2028, 1, 3), "recursion-factorial");
        ExecutionJob otherMemberJob = ExecutionJob.createGrading(otherMemberId, "recursion-factorial", factorialVersion, "c", "code", now);
        ExecutionJob otherExerciseJob = ExecutionJob.createGrading(memberId, "recursion-power", powerVersion, "c", "code", now);
        for (ExecutionJob job : List.of(otherMemberJob, otherExerciseJob)) {
            job.complete("{}", false);
            executionJobRepository.save(job);

        }
        entityManager.flush();
        DefaultOAuth2User user = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of("member_id", memberId.toString()), "member_id");

        // when / then
        try (MockedStatic<Instant> clock = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS)) {
            clock.when(Instant::now).thenReturn(now);
            mockMvc.perform(get("/api/learning/today").with(oauth2Login().oauth2User(user)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.attempted").value(false));
        }
    }

    /**
     * 서버 시각을 고정한 회원 학습 기록 조회
     * @param timestamp 고정할 서버 시각
     * @param query 조회 URL에 붙일 쿼리 문자열
     * @return 학습 기록 HTTP 응답 검증 대상
     */
    private ResultActions findHistory(Instant timestamp, String query) throws Exception {
        DefaultOAuth2User user = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_USER")), Map.of("member_id", memberId.toString()), "member_id");
        try (MockedStatic<Instant> clock = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS)) {
            clock.when(Instant::now).thenReturn(timestamp);
            return mockMvc.perform(get("/api/learning/history" + query).with(oauth2Login().oauth2User(user)));
        }
    }

    /**
     * 회원의 지정 학습 날짜에 최초 통과 제출과 완료 기록 저장
     * @param ownerId 기록을 소유할 회원 ID
     * @param date 완료 처리할 학습 날짜
     * @return 통과 제출 ID
     */
    private UUID saveCompletion(UUID ownerId, LocalDate date) {
        Instant acceptedAt = date.atTime(6, 0).atZone(ZoneId.of("Asia/Seoul")).toInstant();
        dailyLearningRepository.assign(date, "recursion-factorial");
        UUID submissionId = savePass(ownerId, "recursion-factorial", factorialVersion, "c", acceptedAt);
        dailyLearningCompletionRepository.complete(ownerId, date, submissionId, acceptedAt.plusSeconds(1));
        return submissionId;
    }

    /**
     * 저장된 콘텐츠의 필수 테스트마다 통과 결과 생성
     */
    private UUID savePass(UUID ownerId, String exerciseId, String version, String language, Instant acceptedAt) {
        ExecutionJob job = ExecutionJob.createGrading(ownerId, exerciseId, version, language, "code", acceptedAt);
        job.complete("{}", false);
        executionJobRepository.save(job);
        JsonNode snapshot = exerciseService.findSnapshot(exerciseId, version, language);
        for (JsonNode test : snapshot.path("sources").path(language).path("tests")) {
            entityManager.persist(ExecutionTestResult.create(job.getId(), test.path("id").asString(), "{}", true));
        }
        return job.getId();
    }
}
