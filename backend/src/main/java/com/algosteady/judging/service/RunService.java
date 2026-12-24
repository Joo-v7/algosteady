package com.algosteady.judging.service;

import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.judging.domain.TestVerdict;
import com.algosteady.judging.dto.request.RunRequestDto;
import com.algosteady.judging.dto.response.RunResponseDto;
import com.algosteady.judging.dto.response.TestResultResponseDto;
import com.algosteady.judging.runner.language.LanguageSpec;
import com.algosteady.judging.runner.model.ExecutionRequest;
import com.algosteady.judging.runner.model.ExecutionResult;
import com.algosteady.judging.runner.model.PreparationResult;
import com.algosteady.judging.runner.model.TestExecutionResult;
import com.algosteady.judging.runner.model.TestInput;
import com.algosteady.judging.runner.service.CodeExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeoutException;

/**
 * 공개 예제 한 건을 실행하고 저장 없이 판정 결과 반환
 *
 * @author Joo
 * @since 2026.12
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RunService {

    private final ExerciseService exerciseService;
    private final CodeExecutionService codeExecutionService;
    private final JsonMapper jsonMapper;

    /**
     * 서버에서 검증한 예제 입력과 호출 코드로 사용자 코드 실행
     * @param request 언어와 코드, 선택한 공개 예제
     * @return 준비 단계와 예제 판정 결과
     */
    public RunResponseDto run(RunRequestDto request) {
        String language = request.getLanguage();
        JsonNode snapshot = exerciseService.findSnapshot(request.getExerciseId(), request.getContentVersion(), language);
        JsonNode example = exerciseService.findPublicExample(snapshot, language, request.getExampleId());

        String harness = snapshot.path("sources").path(language).path("harness").asString();
        TestInput input = new TestInput(request.getExampleId(), example.path("input").asString());
        ExecutionRequest execution = new ExecutionRequest(LanguageSpec.fromId(language), request.getCode(), harness, List.of(input));

        // 콘텐츠 조회를 마친 뒤 제출과 같은 큐에서 실행 순서를 기다림
        ExecutionResult result;
        try {
            result = codeExecutionService.executeExample(execution);
        } catch (TimeoutException | RejectedExecutionException | CancellationException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "실행 요청이 많습니다. 잠시 후 다시 시도해 주세요.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "실행이 중단되었습니다. 다시 시도해 주세요.", exception);
        } catch (IOException exception) {
            log.error("예제 실행 환경 오류", exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "실행 환경을 사용할 수 없습니다.", exception);
        }

        // 실행 환경 장애와 사용자의 컴파일·실행 오류 구분
        TestExecutionResult actual = result.tests().getFirst();
        if (result.preparation().status() == PreparationResult.Status.ENVIRONMENT_ERROR
                || actual.status() == TestExecutionResult.Status.ENVIRONMENT_ERROR) {
            log.error("예제 실행 환경 장애: 준비={}, 실행={}", result.preparation().status(), actual.status());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "실행 환경을 사용할 수 없습니다.");
        }

        JsonNode expected = example.path("expected");
        TestResultResponseDto test = TestResultResponseDto.builder()
                .testId(actual.testId())
                .criterionId(example.path("criterionId").asString())
                .description(example.path("description").asString())
                .input(input.input())
                .expected(expected)
                .actual(jsonMapper.valueToTree(actual))
                .passed(TestVerdict.matches(actual, expected))
                .build();

        return RunResponseDto.builder()
                .preparation(jsonMapper.valueToTree(result.preparation()))
                .test(test)
                .build();
    }
}
