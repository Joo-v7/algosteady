package com.algosteady.learning.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.UUID;

/**
 * 완료한 학습 날짜와 해결한 과제 수
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class LearningHistoryDayResponseDto {

    /** 완료한 학습 날짜 */
    private LocalDate learningDate;
    /** 해당 날짜의 첫 정답 제출 ID */
    private UUID submissionId;
    /** 같은 과제의 언어·버전·재제출을 한 번만 센 해결 수 */
    private int solvedCount;
}
