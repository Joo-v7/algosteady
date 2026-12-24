package com.algosteady.judging.domain;

import com.algosteady.judging.runner.model.TestExecutionResult;
import tools.jackson.databind.JsonNode;

/**
 * 공개 예제와 제출 테스트에 공통으로 적용하는 판정 기준
 *
 * @author Joo
 * @since 2026.12
 */
public final class TestVerdict {

    private TestVerdict() {
    }

    /**
     * 실행 상태와 기대 출력·종료 조건 비교
     * @param result 테스트 실행 결과
     * @param expected 콘텐츠의 기대값
     * @return 모든 조건의 일치 여부
     */
    public static boolean matches(TestExecutionResult result, JsonNode expected) {
        if (result.status() != TestExecutionResult.Status.COMPLETED) {
            return false;
        }

        boolean hasErrorOutput = !result.stderr().isBlank();
        return Integer.valueOf(expected.path("exitCode").asInt()).equals(result.exitCode())
                && expected.path("stderrRequired").asBoolean() == hasErrorOutput
                && normalizeOutput(expected.path("stdout").asString()).equals(normalizeOutput(result.stdout()));
    }

    private static String normalizeOutput(String output) {
        // 마지막 개행 하나만 허용하고 공백과 추가 빈 줄은 그대로 비교
        String normalized = output.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.endsWith("\n")) {
            return normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
