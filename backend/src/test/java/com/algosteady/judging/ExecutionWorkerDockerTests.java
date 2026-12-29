package com.algosteady.judging;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.ExecutionJob;
import com.algosteady.judging.runner.infrastructure.DockerContainerManager;
import com.algosteady.judging.runner.infrastructure.DockerExecutionSession;
import com.algosteady.judging.service.JudgingService;
import com.algosteady.judging.dto.request.RunRequestDto;
import com.algosteady.judging.repository.ExecutionJobRepository;
import com.algosteady.judging.repository.ExecutionTestResultRepository;
import com.algosteady.member.service.MemberService;
import com.algosteady.submission.dto.request.SubmissionRequestDto;
import com.algosteady.submission.service.SubmissionService;
import com.algosteady.support.PostgresTestConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * 공개 예제 직접 응답과 제출 작업자의 실제 Docker 실행 검증
 *
 * @author Joo
 * @since 2026.12
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class ExecutionWorkerDockerTests {

    @LocalServerPort
    private int port;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private ExecutionJobRepository executionJobRepository;

    @Autowired
    private ExecutionTestResultRepository executionTestResultRepository;

    @Autowired
    private MemberService memberService;

    @Autowired
    private SubmissionService submissionService;

    @Autowired
    private ExerciseService exerciseService;

    @Autowired
    private JudgingService judgingService;

    @MockitoSpyBean
    private DockerContainerManager containers;

    @Test
    @DisplayName("실제 제출 컨테이너 두 개가 동시에 열린 동안 세 번째 제출은 메모리에서 대기합니다.")
    void submit_success_withTwoConcurrentContainers() throws Exception {
        // given
        UUID memberId = memberService.login("test", UUID.randomUUID().toString(), "pool@example.com", "회원").getId();
        String version = exerciseService.findDetails("stack-array", "c").getVersion();
        SubmissionRequestDto request = SubmissionRequestDto.builder()
                .exerciseId("stack-array").contentVersion(version).language("c").code("invalid C code").build();
        CountDownLatch opened = new CountDownLatch(2);
        CountDownLatch resume = new CountDownLatch(1);
        Mockito.doAnswer(call -> {
            DockerExecutionSession session = (DockerExecutionSession) call.callRealMethod();
            opened.countDown();
            try {
                if (!resume.await(30, TimeUnit.SECONDS)) {
                    throw new IOException("테스트 대기 시간 초과");
                }
                return session;
            } catch (Exception exception) {
                session.close();
                throw exception;
            }
        }).when(containers).open(Mockito.any());

        // when
        UUID first = submissionService.register(memberId, request).getJobId();
        UUID second = submissionService.register(memberId, request).getJobId();
        UUID third = submissionService.register(memberId, request).getJobId();
        try {
            assertThat(opened.await(20, TimeUnit.SECONDS)).isTrue();
            assertThat(judgingService.findById(first, memberId).getStatus()).isEqualTo("RUNNING");
            assertThat(judgingService.findById(second, memberId).getStatus()).isEqualTo("RUNNING");
            assertThat(judgingService.findById(third, memberId).getStatus()).isEqualTo("QUEUED");
            assertThat(executionJobRepository.findAllById(List.of(first, second, third))).isEmpty();
            assertThat(submissionService.findAll(memberId, "stack-array", null, "c", 0, 20).getTotalElements()).isZero();
        } finally {
            resume.countDown();
        }

        // then
        for (UUID id : List.of(first, second, third)) {
            await().atMost(Duration.ofSeconds(30)).until(() -> executionJobRepository.existsById(id));
            assertThat(judgingService.findById(id, memberId).getPreparation().path("status").asString()).isEqualTo("FAILED");
            assertThat(executionTestResultRepository.findAllByJobId(id)).isNotEmpty();
        }
    }

    @Test
    @DisplayName("프로그램이 널 문자를 출력해도 제출과 오답 판정을 PostgreSQL에 남깁니다.")
    void storesSubmissionWithNullByteOutput() {
        // given
        UUID memberId = memberService.login("test", UUID.randomUUID().toString(), "output@example.com", "회원").getId();
        String version = exerciseService.findDetails("stack-array", "python").getVersion();
        String reference = exerciseService.findReference("stack-array", version, "python").getCode();
        SubmissionRequestDto request = SubmissionRequestDto.builder()
                .exerciseId("stack-array").contentVersion(version).language("python")
                .code(reference + "\nprint('\\x00', end='')\n").build();

        // when
        UUID id = submissionService.register(memberId, request).getJobId();
        await().atMost(Duration.ofSeconds(60)).until(() -> executionJobRepository.existsById(id));

        // then
        assertThat(executionTestResultRepository.findAllByJobId(id)).isNotEmpty().allSatisfy(result -> {
            assertThat(result.isPassed()).isFalse();
            assertThat(jsonMapper.readTree(result.getResult()).path("stdout").asString()).startsWith("?");
        });
    }

    @Test
    @DisplayName("예제는 HTTP 응답으로만 반환하고 전체 제출은 작업자가 실행해 저장합니다.")
    void run_success_withRealWorker() throws Exception {
        // given
        URI api = URI.create("http://127.0.0.1:" + port + "/api/");
        try (HttpClient client = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .build()) {
            JsonNode csrf = get(client, api.resolve("auth/csrf"));
            JsonNode exercise = get(client, api.resolve("exercises/stack-array?language=c"));
            String version = exercise.path("version").asString();
            JsonNode reference = get(client, api.resolve("exercises/stack-array/reference?language=c&contentVersion=" + version));
            RunRequestDto request = RunRequestDto.builder()
                    .exerciseId("stack-array")
                    .contentVersion(version)
                    .language("c")
                    .code(reference.path("code").asString())
                    .exampleId("public-example")
                    .build();
            long jobsBefore = executionJobRepository.count();
            long resultsBefore = executionTestResultRepository.count();
            HttpRequest registration = HttpRequest.newBuilder(api.resolve("runs"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .header(csrf.path("headerName").asString(), csrf.path("token").asString())
                    .POST(HttpRequest.BodyPublishers.ofString(jsonMapper.writeValueAsString(request)))
                    .build();

            // when
            HttpResponse<String> response = client.send(registration, HttpResponse.BodyHandlers.ofString());

            // then
            assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
            JsonNode run = jsonMapper.readTree(response.body());
            assertThat(run.has("jobId")).isFalse();
            assertThat(run.has("code")).isFalse();
            assertThat(run.path("preparation").path("status").asString()).isEqualTo("SUCCEEDED");
            JsonNode test = run.path("test");
            assertThat(test.path("testId").asString()).isEqualTo(request.getExampleId());
            assertThat(test.path("passed").asBoolean()).isTrue();
            assertThat(test.path("actual").path("stdout").asString()).isEqualTo("PEEK 20\nPOP 20\nPOP 10\nEMPTY 1\n");
            assertThat(executionJobRepository.count()).isEqualTo(jobsBefore);
            assertThat(executionTestResultRepository.count()).isEqualTo(resultsBefore);

            // 같은 코드를 제출하면 실제 작업자가 전체 테스트를 실행하고 결과를 저장
            UUID memberId = memberService.login("test", UUID.randomUUID().toString(), "worker@example.com", "테스트 회원").getId();
            UUID jobId = submissionService.register(memberId, SubmissionRequestDto.builder()
                    .exerciseId(request.getExerciseId())
                    .contentVersion(version)
                    .language(request.getLanguage())
                    .code(request.getCode())
                    .build()).getJobId();
            ExecutionJob job = await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(250))
                    .until(() -> executionJobRepository.findById(jobId).orElse(null), result -> result != null && result.getCompletedAt() != null);
            assertThat(job.getStatus()).as("채점 실패 원인 %s", job.getMessage()).isEqualTo(ExecutionJob.Status.COMPLETED);
            assertThat(job.getCode()).isEqualTo(request.getCode());
            assertThat(executionTestResultRepository.findAllByJobId(jobId))
                    .hasSizeGreaterThan(1)
                    .allMatch(saved -> saved.isPassed())
                    .anyMatch(saved -> saved.getTestId().equals(request.getExampleId()));
        }
    }

    /**
     * 같은 세션에서 API를 조회하고 응답 상태 확인
     * @param client 쿠키를 유지하는 HTTP 클라이언트
     * @param uri 조회할 API 주소
     * @return 응답 JSON
     */
    private JsonNode get(HttpClient client, URI uri) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return jsonMapper.readTree(response.body());
    }
}
