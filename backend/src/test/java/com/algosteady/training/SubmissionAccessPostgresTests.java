package com.algosteady.training;

import com.algosteady.exercise.dto.response.ExerciseDetailsResponseDto;
import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.service.ExecutionWorker;
import com.algosteady.member.service.MemberService;
import com.algosteady.training.dto.request.SubmissionRequestDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.OAuth2LoginRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oauth2Login;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 비회원 실행 허용 및 제출·채점 결과의 회원별 접근 검증
 *
 * @author Joo
 * @since 2026.10
 */
@SpringBootTest
@Transactional
@EnabledIfSystemProperty(named = "algosteady.postgres.tests", matches = "true")
class SubmissionAccessPostgresTests {

    @MockitoBean
    private ExecutionWorker executionWorker;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private MemberService memberService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private ExecutionJobRepository executionJobRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JsonMapper jsonMapper;

    private MockMvc mockMvc;
    private UUID memberId;
    private UUID otherMemberId;
    private ExerciseDetailsResponseDto exercise;
    private String submissionBody;

    @BeforeEach
    void setUp() {
        memberId = memberService.login("test", UUID.randomUUID().toString(), "owner@example.com", "제출 회원").getId();
        otherMemberId = memberService.login("test", UUID.randomUUID().toString(), "other@example.com", "다른 회원").getId();
        exercise = exerciseService.findDetails("stack-array", "c");
        submissionBody = jsonMapper.writeValueAsString(SubmissionRequestDto.builder()
                .exerciseId(exercise.getId())
                .contentVersion(exercise.getVersion())
                .language("c")
                .code("private submission code")
                .build());
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("비회원도 공개 예제를 실행하고 해당 실행 결과를 조회합니다.")
    void run_success_withoutLogin() throws Exception {
        // given
        String body = jsonMapper.writeValueAsString(Map.of(
                "exerciseId", exercise.getId(),
                "contentVersion", exercise.getVersion(),
                "language", "c",
                "code", "public example code",
                "exampleId", exercise.getPublicExamples().get(0).path("id").asString()));

        // when
        JsonNode response = jsonMapper.readTree(mockMvc.perform(post("/api/runs").with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());

        // then
        mockMvc.perform(get("/api/jobs/" + response.path("jobId").asString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kind").value("RUN"))
                .andExpect(jsonPath("$.code").value("public example code"));
    }

    @Test
    @DisplayName("비회원의 제출·기록 요청은 401이며 작업과 제출을 생성하지 않습니다.")
    void submit_fail_withoutLogin() throws Exception {
        // given
        long jobsBefore = executionJobRepository.count();

        // when / then
        mockMvc.perform(post("/api/submissions").with(csrf()).contentType("application/json").content(submissionBody))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/submissions").param("exerciseId", exercise.getId()).param("language", "c"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/submissions/" + UUID.randomUUID()))
                .andExpect(status().isUnauthorized());
        Assertions.assertEquals(jobsBefore, executionJobRepository.count());
    }

    @Test
    @DisplayName("제출 회원은 세션으로 결정하며 제출과 채점 결과를 본인에게만 공개합니다.")
    void findSubmission_success_onlyForOwner() throws Exception {
        // given / when
        JsonNode response = jsonMapper.readTree(mockMvc.perform(post("/api/submissions")
                        .with(loginAs(memberId)).with(csrf())
                        .param("memberId", otherMemberId.toString())
                        .header("X-MEMBER-ID", otherMemberId.toString())
                        .contentType("application/json").content(submissionBody))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());
        UUID submissionId = UUID.fromString(response.path("submissionId").asString());
        UUID jobId = UUID.fromString(response.path("jobId").asString());
        entityManager.flush();
        entityManager.clear();

        // then
        Assertions.assertEquals(memberId, executionJobRepository.findById(submissionId).orElseThrow().getMemberId());
        Assertions.assertEquals(memberId, executionJobRepository.findById(jobId).orElseThrow().getMemberId());
        mockMvc.perform(get("/api/submissions/" + submissionId).with(loginAs(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("private submission code"));
        mockMvc.perform(get("/api/jobs/" + jobId).with(loginAs(memberId)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/submissions/" + submissionId).with(loginAs(otherMemberId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/jobs/" + jobId).with(loginAs(otherMemberId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/jobs/" + jobId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/submissions").with(loginAs(memberId)).param("exerciseId", exercise.getId()).param("language", "c"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/submissions").with(loginAs(otherMemberId)).param("exerciseId", exercise.getId()).param("language", "c").param("memberId", memberId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    @DisplayName("DB는 회원이 없는 채점 작업을 거부합니다.")
    void register_fail_withAnonymousGrading() throws Exception {
        // given
        JsonNode response = jsonMapper.readTree(mockMvc.perform(post("/api/submissions").with(loginAs(memberId)).with(csrf()).contentType("application/json").content(submissionBody))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());
        UUID jobId = UUID.fromString(response.path("jobId").asString());
        entityManager.flush();

        // when / then
        Assertions.assertThrows(PersistenceException.class, () -> entityManager.createNativeQuery("UPDATE execution_job SET member_id = NULL WHERE id = :id")
                .setParameter("id", jobId)
                .executeUpdate());
    }

    @Test
    @DisplayName("본인의 예제 실행도 제출 목록·상세에는 포함하지 않습니다.")
    void findSubmission_fail_withRunJob() throws Exception {
        // given
        String body = jsonMapper.writeValueAsString(Map.of(
                "exerciseId", exercise.getId(), "contentVersion", exercise.getVersion(), "language", "c",
                "code", "example code", "exampleId", exercise.getPublicExamples().get(0).path("id").asString()));
        JsonNode response = jsonMapper.readTree(mockMvc.perform(post("/api/runs").with(loginAs(memberId)).with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString());

        // when / then
        mockMvc.perform(get("/api/submissions").with(loginAs(memberId)).param("exerciseId", exercise.getId()).param("language", "c"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/submissions/" + response.path("jobId").asString()).with(loginAs(memberId)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/jobs/" + response.path("jobId").asString()).with(loginAs(memberId)))
                .andExpect(status().isOk());
    }

    /**
     * 지정한 회원 ID의 OAuth 인증 구성
     * @param id 인증할 회원 ID
     * @return HTTP 테스트 요청에 적용할 OAuth 인증
     */
    private OAuth2LoginRequestPostProcessor loginAs(UUID id) {
        DefaultOAuth2User principal = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("OIDC_USER")), Map.of("member_id", id.toString()), "member_id");
        return oauth2Login().oauth2User(principal);
    }
}
