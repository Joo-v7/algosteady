package com.algosteady.submission;

import com.algosteady.exercise.domain.ExerciseContent;
import com.algosteady.exercise.repository.ExerciseContentRepository;
import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.support.GradingFixture;
import com.algosteady.judging.runner.service.CodeExecutionService;
import com.algosteady.judging.runner.service.ExecutionPool;
import com.algosteady.submission.dto.request.SubmissionRequestDto;
import com.algosteady.submission.dto.response.SubmissionResponseDto;
import com.algosteady.submission.service.SubmissionService;
import com.algosteady.support.PostgresTest;
import jakarta.persistence.EntityManager;
import com.algosteady.member.service.MemberService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PostgreSQL 기반 제출 조회·페이지·요약·원본 보존 검증
 *
 * @author Joo
 * @since 2026.11
 */
@PostgresTest
class SubmissionPostgresTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ExerciseContentRepository exerciseContentRepository;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private CodeExecutionService codeExecutionService;

    @Autowired
    private ExecutionPool pool;

    private GradingFixture grading;

    @Autowired
    private ExecutionJobRepository executionJobRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private MemberService memberService;

    private UUID memberId;

    private MockMvc mockMvc;
    private String exerciseId;
    private String contentVersion;

    @BeforeEach
    void setUp() throws Exception {
        grading = new GradingFixture(pool, codeExecutionService);
        memberId = memberService.login("test", UUID.randomUUID().toString(), "test@example.com", "기록 검증 회원").getId();
        DefaultOAuth2User principal = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OIDC_USER")), Map.of("member_id", memberId.toString()), "member_id");
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(oauth2Login().oauth2User(principal)).with(csrf()))
                .apply(springSecurity())
                .build();
        exerciseId = "history-" + UUID.randomUUID();
        ExerciseContent original = exerciseContentRepository.findFirstByExerciseIdOrderByIdDesc("stack-array").orElseThrow();
        contentVersion = original.getContentVersion();
        JsonNode snapshot = jsonMapper.readTree(original.getSnapshot());
        ((ObjectNode) snapshot.path("exercise")).put("id", exerciseId);
        exerciseContentRepository.saveAndFlush(ExerciseContent.create(exerciseId, contentVersion, jsonMapper.writeValueAsString(snapshot), 1));
    }

    @Test
    @DisplayName("최신순 페이지에서 출력 없이 통과 기준을 집계하고 상세에서는 원본과 결과를 조회합니다.")
    void findAll_success_withStoredResults() throws Exception {
        // given
        SubmissionResponseDto older = registerSubmission("older original");
        grading.compilationFailure();
        SubmissionResponseDto latest = registerSubmission("latest original");
        JsonNode snapshot = exerciseService.findSnapshot(exerciseId, contentVersion, "c");
        ArrayList<TestExecutionResult> testResults = new ArrayList<>();
        for (JsonNode test : snapshot.path("sources").path("c").path("tests")) {
            JsonNode expected = test.path("expected");
            TestExecutionResult result = new TestExecutionResult(test.path("id").asString(), TestExecutionResult.Status.COMPLETED,
                    expected.path("stdout").asString(), expected.path("stderrRequired").asBoolean() ? "오류" : "", expected.path("exitCode").asInt(), 1000L, null);
            testResults.add(result);
        }
        grading.finish(new ExecutionResult(new PreparationResult(PreparationResult.Status.SUCCEEDED, "", "", 0, null), testResults));
        entityManager.flush();
        entityManager.clear();

        // when
        ResultActions firstPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "1"));
        ResultActions secondPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "1").param("page", "1"));
        ResultActions details = mockMvc.perform(get("/api/submissions/" + latest.getSubmissionId()));

        // then
        firstPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].submissionId").value(latest.getSubmissionId().toString()))
                .andExpect(jsonPath("$.content[0].job.status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].job.passedCriteria").value(snapshot.path("exercise").path("criteria").size()))
                .andExpect(jsonPath("$.content[0].code").doesNotExist())
                .andExpect(jsonPath("$.content[0].job.tests").doesNotExist());
        secondPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].submissionId").value(older.getSubmissionId().toString()))
                .andExpect(jsonPath("$.content[0].job.status").value("COMPLETED"))
                .andExpect(jsonPath("$.content[0].job.preparationStatus").value("FAILED"))
                .andExpect(jsonPath("$.content[0].job.passedCriteria").value(0));
        details.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("latest original"))
                .andExpect(jsonPath("$.referenceViewed").doesNotExist())
                .andExpect(jsonPath("$.contentVersion").value(contentVersion))
                .andExpect(jsonPath("$.job.jobId").value(latest.getJobId().toString()))
                .andExpect(jsonPath("$.job.tests.length()").value(snapshot.path("sources").path("c").path("tests").size()));
        Assertions.assertThat(executionJobRepository.findById(older.getSubmissionId()).orElseThrow().getCode()).isEqualTo("older original");
        Assertions.assertThat(executionJobRepository.findById(latest.getSubmissionId()).orElseThrow().getCode()).isEqualTo("latest original");
    }

    @Test
    @DisplayName("전체 언어와 날짜별 목록을 본인 제출로 제한하고 오전 6시 경계와 상세 언어를 구분합니다.")
    void findAll_success_withLanguageAndLearningDate() throws Exception {
        // given
        Instant start = Instant.parse("2024-12-28T21:00:00Z");
        UUID otherId = memberService.login("test", UUID.randomUUID().toString(), "other@example.com", "다른 회원").getId();
        ExecutionJob python = ExecutionJob.createGrading(memberId, exerciseId, contentVersion, "python", "print(1)", start);
        ExecutionJob c = ExecutionJob.createGrading(memberId, exerciseId, contentVersion, "c", "int main() {}", start.plusSeconds(86399));
        ExecutionJob other = ExecutionJob.createGrading(otherId, exerciseId, contentVersion, "c", "private", start);
        ExecutionJob next = ExecutionJob.createGrading(memberId, exerciseId, contentVersion, "c", "tomorrow", start.plusSeconds(86400));
        for (ExecutionJob job : List.of(python, c, other, next)) {
            job.complete("{}", false);
            executionJobRepository.save(job);
        }
        entityManager.flush();
        entityManager.clear();

        // when
        ResultActions all = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId));
        ResultActions day = mockMvc.perform(get("/api/submissions").param("learningDate", "2024-12-29"));
        ResultActions details = mockMvc.perform(get("/api/submissions/" + python.getId()));

        // then
        all.andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[2].language").value("python"));
        day.andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].submissionId").value(c.getId().toString()))
                .andExpect(jsonPath("$.content[1].submissionId").value(python.getId().toString()))
                .andExpect(jsonPath("$.content[1].job.exerciseTitle").isNotEmpty());
        details.andExpect(status().isOk())
                .andExpect(jsonPath("$.language").value("python"))
                .andExpect(jsonPath("$.code").value("print(1)"));
        mockMvc.perform(get("/api/submissions").param("learningDate", "2024-12-29").param("exerciseId", exerciseId))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("빈 목록과 범위를 벗어난 페이지는 빈 내용으로 반환합니다.")
    void findAll_success_whenEmptyOrOutOfRange() throws Exception {
        // when
        ResultActions emptyPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c"));

        // then
        emptyPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        // given
        registerSubmission("original");
        grading.compilationFailure();

        // when
        ResultActions outOfRangePage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("page", "99"));
        ResultActions lastIntPage = mockMvc.perform(get("/api/submissions")
                .param("exerciseId", exerciseId)
                .param("language", "c")
                .param("page", "2147483647"));

        // then
        outOfRangePage.andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(1));
        lastIntPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(Integer.MAX_VALUE))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    @DisplayName("기본 페이지는 10건으로 나누고 1~20건의 조회 크기를 허용합니다.")
    void findAll_success_withAllowedPageSizes() throws Exception {
        // given
        for (int index = 0; index < 21; index++) {
            registerSubmission("original " + index);
            grading.compilationFailure();
        }
        entityManager.flush();
        entityManager.clear();

        // when
        ResultActions firstPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c"));
        ResultActions secondPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("page", "1"));
        ResultActions thirdPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("page", "2"));
        ResultActions twentyItems = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "20"));

        // then
        firstPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(21))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content.length()").value(10));
        secondPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content.length()").value(10));
        thirdPage.andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
        twentyItems.andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(20));
    }

    @Test
    @DisplayName("잘못된 조회 조건과 없는 제출을 한국어 오류로 반환하며 데이터를 변경하지 않습니다.")
    void findAll_fail_withInvalidQueries() throws Exception {
        // given
        long jobsBefore = executionJobRepository.count();

        // when
        ResultActions invalidLanguage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "java"));
        ResultActions negativePage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("page", "-1"));
        ResultActions zeroSize = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "0"));
        ResultActions negativeSize = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "-1"));
        ResultActions excessiveSize = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "21"));
        ResultActions hugeSize = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("size", "100000"));
        ResultActions invalidPage = mockMvc.perform(get("/api/submissions").param("exerciseId", exerciseId).param("language", "c").param("page", "invalid"));
        ResultActions invalidSubmissionId = mockMvc.perform(get("/api/submissions/invalid"));
        ResultActions missingSubmission = mockMvc.perform(get("/api/submissions/" + UUID.randomUUID()));

        // then
        invalidLanguage.andExpect(status().isBadRequest());
        negativePage.andExpect(status().isBadRequest());
        zeroSize.andExpect(status().isBadRequest());
        negativeSize.andExpect(status().isBadRequest());
        excessiveSize.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("페이지는 0 이상, 한 페이지의 건수는 1~20이어야 합니다."));
        hugeSize.andExpect(status().isBadRequest());
        invalidPage.andExpect(status().isBadRequest());
        invalidSubmissionId.andExpect(status().isBadRequest());
        missingSubmission.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists());
        Assertions.assertThat(executionJobRepository.count()).isEqualTo(jobsBefore);
    }

    /**
     * 현재 테스트 회원의 코드 제출 등록
     * @param code 제출할 코드
     * @return 제출 ID와 채점 작업 ID
     */
    private SubmissionResponseDto registerSubmission(String code) {
        return submissionService.register(memberId, SubmissionRequestDto.builder()
                .exerciseId(exerciseId)
                .contentVersion(contentVersion)
                .language("c")
                .code(code)
                .build());
    }
}
