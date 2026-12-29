package com.algosteady.judging.repository;

import com.algosteady.judging.domain.ExecutionJob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 채점이 끝난 제출 기록 조회
 *
 * @author Joo
 * @since 2026.10
 */
public interface ExecutionJobRepository extends JpaRepository<ExecutionJob, UUID>, JpaSpecificationExecutor<ExecutionJob> {

    /**
     * 제출 당시 언어·버전의 필수 테스트를 모두 통과했는지 코드와 출력 없이 조회
     * @param memberId 로그인한 회원 ID
     * @param end 조회할 마지막 학습일의 다음 날 오전 6시, 미포함
     * @return 접수 시각순 과제별 제출과 통과 여부
     */
    @Query(value = """
            SELECT s.id
                 , s.exercise_id AS "exerciseId"
                 , s.submitted_at AS "submittedAt"
                 , s.status = 'COMPLETED'
                   AND jsonb_array_length(c.snapshot -> 'sources' -> s.language -> 'tests') > 0
                   AND NOT EXISTS (
                       SELECT 1
                         FROM jsonb_array_elements(c.snapshot -> 'sources' -> s.language -> 'tests') t
                         LEFT JOIN submission_test_result r
                           ON r.submission_id = s.id
                          AND r.test_id = t ->> 'id'
                        WHERE r.passed IS NOT TRUE
                   ) AS passed
              FROM submission s
              JOIN exercise_content c
                ON c.exercise_id = s.exercise_id
               AND c.content_version = s.content_version
             WHERE s.member_id = :memberId
               AND s.submitted_at < :end
             ORDER BY s.submitted_at, s.id
            """, nativeQuery = true)
    List<LearningSubmission> findLearningSubmissions(@Param("memberId") UUID memberId, @Param("end") Instant end);

    /**
     * 회원 본인의 제출 조회
     * @param id 작업 ID
     * @param memberId 로그인한 회원 ID
     * @return 회원 소유 제출
     */
    Optional<ExecutionJob> findByIdAndMemberId(UUID id, UUID memberId);

    /**
     * 회원이 지정 기간에 실습을 제출했는지 조회
     * @param memberId 인증된 회원 ID
     * @param exerciseId 해당 날짜의 배정 실습
     * @param start 오전 6시의 학습 시작 시각, 포함
     * @param end 다음 날 오전 6시, 미포함
     * @return 해당 기간의 제출 존재 여부
     */
    boolean existsByMemberIdAndExerciseIdAndSubmittedAtGreaterThanEqualAndSubmittedAtLessThan(UUID memberId, String exerciseId, Instant start, Instant end);
}
