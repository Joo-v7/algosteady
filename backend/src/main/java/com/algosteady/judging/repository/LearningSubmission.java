package com.algosteady.judging.repository;

import java.time.Instant;
import java.util.UUID;

/**
 * 학습일 집계에 필요한 제출 정보
 *
 * @author Joo
 * @since 2026.12
 */
public interface LearningSubmission {

    /** @return 제출 ID */
    UUID getId();

    /** @return 언어와 버전에 공통으로 사용하는 과제 ID */
    String getExerciseId();

    /** @return 학습일을 결정하는 제출 접수 시각 */
    Instant getSubmittedAt();

    /** @return 모든 필수 테스트의 통과 여부 */
    boolean getPassed();
}
