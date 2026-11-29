package com.algosteady.judging;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.dto.request.RunRequestDto;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.repository.ExecutionTestResultRepository;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.service.ExecutionWorker;
import com.algosteady.judging.service.JudgingService;
import com.algosteady.training.dto.request.SubmissionRequestDto;
import com.algosteady.training.dto.response.SubmissionResponseDto;
import com.algosteady.training.service.SubmissionService;
import jakarta.persistence.EntityManager;
import com.algosteady.member.service.MemberService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PostgreSQL 기반 API 바인딩·저장·재조회 검증
 *
 * @author Joo
 * @since 2026.10
 */
@SpringBootTest
@Transactional
@EnabledIfSystemProperty(named = "algosteady.postgres.tests", matches = "true")
class JudgingApiPostgresTests {

    @MockitoBean
    private ExecutionWorker executionWorker;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ExecutionJobRepository executionJobRepository;

    @Autowired
    private ExecutionTestResultRepository executionTestResultRepository;

    @Autowired
    private JudgingService judgingService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private MemberService memberService;

    private UUID memberId;

    private MockMvc mockMvc;
    private String stackContentVersion;

    @BeforeEach
    void setUp() {
        memberId = memberService.login("test", UUID.randomUUID().toString(), "test@example.com", "기록 검증 회원").getId();
        DefaultOAuth2User principal = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OIDC_USER")), Map.of("member_id", memberId.toString()), "member_id");
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").with(oauth2Login().oauth2User(principal)).with(csrf()))
                .apply(springSecurity())
                .build();
        stackContentVersion = exerciseService.findDetails("stack-array", "c").getVersion();
    }

    @Test
    @DisplayName("DB에 저장한 분류·실습 순서대로 학습 목록을 반환합니다.")
    void findAll_success_withCurriculumOrder() throws Exception {
        // given
        List<String> expectedIds = new ArrayList<>();
        Pattern link = Pattern.compile("\\.\\./content/([^/]+)/exercise\\.json");
        for (String line : Files.readAllLines(Path.of("../docs/curriculum.md"))) {
            Matcher matcher = link.matcher(line);
            if (matcher.find()) {
                expectedIds.add(matcher.group(1));
            }
        }

        // when
        ResultActions response = mockMvc.perform(get("/api/exercises"));

        // then
        response.andExpect(status().isOk());
        JsonNode exercises = jsonMapper.readTree(response.andReturn().getResponse().getContentAsString());
        Assertions.assertEquals(expectedIds, exercises.valueStream().map(item -> item.path("id").asString()).toList());
        entityManager.clear();
        Assertions.assertEquals(1, entityManager.createNativeQuery("SELECT display_order FROM exercise_content WHERE exercise_id = 'recursion-factorial' ORDER BY id DESC LIMIT 1", Integer.class).getSingleResult());
    }

    @ParameterizedTest
    @MethodSource("com.algosteady.support.ExerciseContentSource#languageContents")
    @DisplayName("JSON 실행 요청을 저장하고 DB에서 결과와 원본을 재조회합니다.")
    void register_success_andReloadResults(Resource contentResource, String language) throws Exception {
        // given
        JsonNode metadata = jsonMapper.readTree(contentResource.getContentAsString(StandardCharsets.UTF_8));
        String exerciseId = metadata.path("id").asString();
        String contentVersion = metadata.path("version").asString();
        JsonNode detail = jsonMapper.readTree(mockMvc.perform(get("/api/exercises/" + exerciseId + "?language=" + language)).andReturn().getResponse().getContentAsString());
        String exampleId = detail.path("publicExamples").get(0).path("id").asString();
        String code = "invalid code;";
        RunRequestDto request = RunRequestDto.builder()
                .exerciseId(exerciseId)
                .contentVersion(contentVersion)
                .language(language)
                .code(code)
                .exampleId(exampleId)
                .build();

        // when
        ResultActions registration = mockMvc.perform(post("/api/runs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)));

        // then
        registration.andExpect(status().isAccepted());
        UUID jobId = UUID.fromString(jsonMapper.readTree(registration.andReturn().getResponse().getContentAsString()).path("jobId").asString());
        entityManager.flush();
        entityManager.clear();
        Assertions.assertEquals(code, executionJobRepository.findById(jobId).orElseThrow().getCode());

        // given
        TestExecutionResult testResult = new TestExecutionResult(exampleId, TestExecutionResult.Status.NOT_EXECUTED, "", "", null, null, "컴파일 실패");
        judgingService.saveTest(jobId, testResult, detail.path("publicExamples").get(0).path("expected"));
        judgingService.complete(jobId, new ExecutionResult(new PreparationResult(PreparationResult.Status.FAILED, "", "compiler error", 1, "컴파일 실패"), List.of(testResult)));
        entityManager.flush();
        entityManager.clear();

        // when
        ResultActions details = mockMvc.perform(get("/api/jobs/" + jobId));

        // then
        details.andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.preparation.stderr").value("compiler error"))
                .andExpect(jsonPath("$.tests[0].passed").value(false));
        Assertions.assertEquals(1, executionTestResultRepository.findAllByJobId(jobId).size());
    }

    @Test
    @DisplayName("Python 제출·기록·채점 기준을 C와 분리해 저장하고 조회합니다.")
    void submit_success_withPythonHistory() throws Exception {
        // given
        String exerciseId = "stack-linked";
        String version = exerciseService.findDetails(exerciseId, "python").getVersion();
        String code = exerciseService.findReference(exerciseId, version, "python").getCode();
        SubmissionRequestDto request = SubmissionRequestDto.builder()
                .exerciseId(exerciseId)
                .contentVersion(version)
                .language("python")
                .code(code)
                .build();

        // when
        ResultActions registration = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(request)));

        // then
        registration.andExpect(status().isAccepted());
        JsonNode ids = jsonMapper.readTree(registration.andReturn().getResponse().getContentAsString());
        UUID submissionId = UUID.fromString(ids.path("submissionId").asString());
        UUID jobId = UUID.fromString(ids.path("jobId").asString());
        entityManager.flush();
        entityManager.clear();
        Assertions.assertEquals("python", executionJobRepository.findById(submissionId).orElseThrow().getLanguage());
        Assertions.assertEquals("python", executionJobRepository.findById(jobId).orElseThrow().getLanguage());
        mockMvc.perform(get("/api/submissions/" + submissionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.job.criteria.length()").value(9));
        mockMvc.perform(get("/api/submissions?exerciseId=" + exerciseId + "&language=python"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/submissions?exerciseId=" + exerciseId + "&language=c"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    @DisplayName("입력 형식, 지원 언어, 공개 예시와 없는 자원에 올바른 오류를 반환합니다.")
    void register_fail_withInvalidInput() throws Exception {
        // given
        String privateExampleRequest = """
                {"exerciseId":"stack-array","contentVersion":"%s","language":"c","code":"x","exampleId":"private"}
                """.formatted(stackContentVersion);

        // when
        ResultActions missingFields = mockMvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content("{}"));
        ResultActions invalidJson = mockMvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content("{"));
        ResultActions privateExample = mockMvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(privateExampleRequest));
        ResultActions invalidLanguage = mockMvc.perform(get("/api/exercises/stack-array?language=java"));
        ResultActions missingExercise = mockMvc.perform(get("/api/exercises/missing?language=c"));
        ResultActions missingVersion = mockMvc.perform(get("/api/exercises/stack-array/reference?language=c&contentVersion=missing"));
        ResultActions missingJob = mockMvc.perform(get("/api/jobs/" + UUID.randomUUID()));
        ResultActions invalidJobId = mockMvc.perform(get("/api/jobs/not-a-uuid"));

        // then
        missingFields.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
        invalidJson.andExpect(status().isBadRequest());
        privateExample.andExpect(status().isBadRequest());
        invalidLanguage.andExpect(status().isBadRequest());
        missingExercise.andExpect(status().isNotFound());
        missingVersion.andExpect(status().isNotFound());
        missingJob.andExpect(status().isNotFound());
        invalidJobId.andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("재시작 복구는 실행 중인 작업만 실패로 바꾸고 대기 작업을 보존합니다.")
    void recover_success_onlyRunningJobs() {
        // given
        ExecutionJob running = ExecutionJob.createGrading(memberId, "stack-array", stackContentVersion, "c", "code", Instant.now());
        running.markRunning();
        executionJobRepository.save(running);
        ExecutionJob queued = executionJobRepository.save(ExecutionJob.createGrading(memberId, "stack-array", stackContentVersion, "c", "code", Instant.now()));
        entityManager.flush();
        entityManager.clear();

        // when
        judgingService.recoverInterrupted();
        entityManager.flush();
        entityManager.clear();

        // then
        Assertions.assertEquals(ExecutionJob.Status.FAILED, executionJobRepository.findById(running.getId()).orElseThrow().getStatus());
        Assertions.assertEquals(ExecutionJob.Status.QUEUED, executionJobRepository.findById(queued.getId()).orElseThrow().getStatus());
    }

    @ParameterizedTest
    @MethodSource("com.algosteady.support.ExerciseContentSource#languageContents")
    @DisplayName("매번 새 제출과 전체 채점 작업을 저장하고 기준별 결과를 재조회합니다.")
    void submit_success_withOriginalAndFullGrading(Resource contentResource, String language) throws Exception {
        // given
        JsonNode metadata = jsonMapper.readTree(contentResource.getContentAsString(StandardCharsets.UTF_8));
        String exerciseId = metadata.path("id").asString();
        String contentVersion = metadata.path("version").asString();
        SubmissionRequestDto request = SubmissionRequestDto.builder()
                .exerciseId(exerciseId)
                .contentVersion(contentVersion)
                .language(language)
                .code("original code")
                .build();
        String body = jsonMapper.writeValueAsString(request);

        // when
        ResultActions registration = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content(body));

        // then
        registration.andExpect(status().isAccepted());
        JsonNode ids = jsonMapper.readTree(registration.andReturn().getResponse().getContentAsString());
        UUID submissionId = UUID.fromString(ids.path("submissionId").asString());
        UUID jobId = UUID.fromString(ids.path("jobId").asString());
        entityManager.flush();
        entityManager.clear();
        ExecutionJob original = executionJobRepository.findById(submissionId).orElseThrow();
        Assertions.assertEquals("original code", original.getCode());
        Assertions.assertEquals(submissionId, jobId);
        Assertions.assertEquals(jobId, original.getId());
        Assertions.assertEquals(ExecutionJob.Kind.GRADING, executionJobRepository.findById(jobId).orElseThrow().getKind());

        // when
        ResultActions queuedJob = mockMvc.perform(get("/api/jobs/" + jobId));

        // then
        JsonNode queuedResponse = jsonMapper.readTree(queuedJob.andReturn().getResponse().getContentAsString());
        JsonNode snapshot = exerciseService.findSnapshot(exerciseId, contentVersion, language);
        Assertions.assertEquals(snapshot.path("exercise").path("criteria").size(), queuedResponse.path("criteria").size());
        Assertions.assertTrue(queuedResponse.path("tests").isEmpty());
        Assertions.assertNull(executionJobRepository.findById(jobId).orElseThrow().getExampleId());

        // given
        ArrayList<TestExecutionResult> actualResults = new ArrayList<>();
        for (JsonNode test : snapshot.path("sources").path(language).path("tests")) {
            JsonNode expected = test.path("expected");
            TestExecutionResult actual = new TestExecutionResult(test.path("id").asString(), TestExecutionResult.Status.COMPLETED,
                    expected.path("stdout").asString(), expected.path("stderrRequired").asBoolean() ? "오류" : "", expected.path("exitCode").asInt(), 1000L, null);
            judgingService.saveTest(jobId, actual, expected);
            actualResults.add(actual);
        }
        judgingService.complete(jobId, new ExecutionResult(new PreparationResult(PreparationResult.Status.SUCCEEDED, "", "", 0, null), actualResults));
        entityManager.flush();
        entityManager.clear();

        // when
        ResultActions completedJob = mockMvc.perform(get("/api/jobs/" + jobId));

        // then
        JsonNode completedResponse = jsonMapper.readTree(completedJob.andReturn().getResponse().getContentAsString());
        Assertions.assertEquals(snapshot.path("sources").path(language).path("tests").size(), completedResponse.path("tests").size());
        for (JsonNode criterion : completedResponse.path("criteria")) {
            Assertions.assertEquals("PASSED", criterion.path("status").asString());
        }

        // when
        ResultActions secondRegistration = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content(body));

        // then
        JsonNode second = jsonMapper.readTree(secondRegistration.andReturn().getResponse().getContentAsString());
        Assertions.assertNotEquals(submissionId.toString(), second.path("submissionId").asString());
        Assertions.assertNotEquals(jobId.toString(), second.path("jobId").asString());
        Assertions.assertEquals("original code", executionJobRepository.findById(submissionId).orElseThrow().getCode());
    }

    @Test
    @DisplayName("제출 트랜잭션이 실패하면 원본과 채점 작업이 롤백됩니다.")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void submit_fail_rollsBackSubmissionAndJobTogether() {
        // given
        AtomicReference<UUID> submissionId = new AtomicReference<>();
        AtomicReference<UUID> jobId = new AtomicReference<>();
        SubmissionRequestDto request = SubmissionRequestDto.builder()
                .exerciseId("stack-array")
                .contentVersion(stackContentVersion)
                .language("c")
                .code("original")
                .build();

        // when / then
        Assertions.assertThrows(IllegalStateException.class, () -> new TransactionTemplate(transactionManager).execute(status -> {
            SubmissionResponseDto response = submissionService.register(memberId, request);
            submissionId.set(response.getSubmissionId());
            jobId.set(response.getJobId());
            entityManager.flush();
            throw new IllegalStateException("검증용 롤백");
        }));
        Assertions.assertEquals(submissionId.get(), jobId.get());
        Assertions.assertFalse(executionJobRepository.existsById(jobId.get()));
    }

    @Test
    @DisplayName("잘못된 제출 입력은 채점 작업을 생성하지 않습니다.")
    void submit_fail_withInvalidInput() throws Exception {
        // given
        long jobsBefore = executionJobRepository.count();
        String missingCodeRequest = """
                {"exerciseId":"stack-array","contentVersion":"%s","language":"c"}
                """.formatted(stackContentVersion);
        String invalidLanguageRequest = """
                {"exerciseId":"stack-array","contentVersion":"%s","language":"java","code":"x"}
                """.formatted(stackContentVersion);
        String missingVersionRequest = """
                {"exerciseId":"stack-array","contentVersion":"missing","language":"c","code":"x"}
                """;

        // when
        ResultActions missingFields = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content("{}"));
        ResultActions missingCode = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content(missingCodeRequest));
        ResultActions invalidLanguage = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content(invalidLanguageRequest));
        ResultActions missingVersion = mockMvc.perform(post("/api/submissions").contentType(MediaType.APPLICATION_JSON).content(missingVersionRequest));

        // then
        missingFields.andExpect(status().isBadRequest());
        missingCode.andExpect(status().isBadRequest());
        invalidLanguage.andExpect(status().isBadRequest());
        missingVersion.andExpect(status().isNotFound());
        Assertions.assertEquals(jobsBefore, executionJobRepository.count());
    }
}
