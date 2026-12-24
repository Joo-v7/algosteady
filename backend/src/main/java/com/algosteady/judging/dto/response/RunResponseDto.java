package com.algosteady.judging.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import tools.jackson.databind.JsonNode;

/**
 * 저장하지 않는 공개 예제의 실행 결과
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RunResponseDto {

    /** 컴파일 또는 문법 검사 결과 */
    private JsonNode preparation;
    /** 선택한 공개 예제의 실행 결과와 통과 여부 */
    private TestResultResponseDto test;
}
