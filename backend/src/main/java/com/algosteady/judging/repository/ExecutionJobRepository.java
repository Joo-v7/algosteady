package com.algosteady.judging.repository;

import com.algosteady.judging.domain.ExecutionJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * 채점이 끝난 제출 기록 조회
 *
 * @author Joo
 * @since 2026.10
 */
public interface ExecutionJobRepository extends JpaRepository<ExecutionJob, UUID> {

    /**
     * 회원·실습·언어별 제출 작업을 최신순 페이지로 조회
     * @param memberId 로그인한 회원 ID
     * @param exerciseId 조회할 실습 ID
     * @param language 구현 언어 코드
     * @param pageable 페이지 번호와 크기
     * @return 지정한 회원·실습·언어의 작업 페이지
     */
    Page<ExecutionJob> findByMemberIdAndExerciseIdAndLanguageOrderBySubmittedAtDescIdDesc(UUID memberId, String exerciseId, String language, Pageable pageable);

    long countByMemberIdAndExerciseIdAndLanguage(UUID memberId, String exerciseId, String language);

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
