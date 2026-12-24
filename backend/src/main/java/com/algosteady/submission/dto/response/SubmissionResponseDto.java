package com.algosteady.submission.dto.response;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

/**
 * 제출 ID 및 채점 작업 ID
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SubmissionResponseDto {

    /** 제출 ID */
    private UUID submissionId;
    /** 실행·채점 작업 ID */
    private UUID jobId;

    /**
     * 접수한 제출 식별자의 응답 변환
     * @param jobId 제출 원본을 포함한 채점 작업 ID
     * @return 제출 ID와 작업 ID 응답
     */
    public static SubmissionResponseDto from(UUID jobId) {
        return SubmissionResponseDto.builder()
                .submissionId(jobId)
                .jobId(jobId)
                .build();
    }
}
