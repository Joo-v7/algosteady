package com.algosteady.judging.repository;

import com.algosteady.judging.domain.ExecutionJob;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 대기 작업의 등록순 조회
 *
 * @author Joo
 * @since 2026.10
 */
public interface ExecutionJobRepository extends JpaRepository<ExecutionJob, UUID> {

    /**
     * 지정한 상태의 가장 오래된 작업을 잠금 조회
     * @param status 조회할 작업 상태
     * @return 지정한 상태 중 가장 먼저 등록된 작업
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ExecutionJob> findFirstByStatusOrderByQueuedAtAscIdAsc(ExecutionJob.Status status);

    /**
     * 지정한 상태의 작업 조회
     * @param status 조회할 작업 상태
     * @return 지정한 상태의 작업 목록
     */
    List<ExecutionJob> findAllByStatus(ExecutionJob.Status status);

    /**
     * 회원·실습·언어별 제출 작업을 최신순 페이지로 조회
     * @param memberId 로그인한 회원 ID
     * @param exerciseId 조회할 실습 ID
     * @param language 구현 언어 코드
     * @param kind 조회할 작업 유형
     * @param pageable 페이지 번호와 크기
     * @return 지정한 회원·실습·언어·유형의 작업 페이지
     */
    Page<ExecutionJob> findByMemberIdAndExerciseIdAndLanguageAndKindOrderByQueuedAtDescIdDesc(UUID memberId, String exerciseId, String language, ExecutionJob.Kind kind, Pageable pageable);

    /**
     * 회원 본인의 지정 유형 작업 조회
     * @param id 작업 ID
     * @param memberId 로그인한 회원 ID
     * @param kind 조회할 작업 유형
     * @return 회원 소유이며 지정한 유형인 작업
     */
    Optional<ExecutionJob> findByIdAndMemberIdAndKind(UUID id, UUID memberId, ExecutionJob.Kind kind);

    /**
     * 회원이 지정 기간에 실습을 제출했는지 조회
     * @param memberId 인증된 회원 ID
     * @param exerciseId 해당 날짜의 배정 실습
     * @param kind 조회할 작업 유형
     * @param start 오전 6시의 학습 시작 시각, 포함
     * @param end 다음 날 오전 6시, 미포함
     * @return 해당 기간의 제출 존재 여부
     */
    boolean existsByMemberIdAndExerciseIdAndKindAndQueuedAtGreaterThanEqualAndQueuedAtLessThan(UUID memberId, String exerciseId, ExecutionJob.Kind kind, Instant start, Instant end);
}
