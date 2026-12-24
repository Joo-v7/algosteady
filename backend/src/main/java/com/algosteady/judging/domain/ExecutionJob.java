package com.algosteady.judging.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * 메모리에서 처리한 뒤 최종 상태만 저장하는 제출
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "submission")
public class ExecutionJob {

    /**
     * 작업 진행 상태
     */
    public enum Status {
        QUEUED,
        RUNNING,
        COMPLETED,
        FAILED
    }

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID memberId;

    @Column(nullable = false)
    private String exerciseId;

    @Column(nullable = false)
    private String contentVersion;

    @Column(nullable = false)
    private String language;

    @Column(nullable = false, columnDefinition = "text")
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(nullable = false)
    private Instant submittedAt;

    private Instant startedAt;

    private Instant completedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String preparation;

    @Column(columnDefinition = "text")
    private String message;

    private ExecutionJob(UUID id, UUID memberId, String exerciseId, String contentVersion, String language, String code, Instant acceptedAt) {
        this.id = id;
        this.memberId = memberId;
        this.exerciseId = exerciseId;
        this.contentVersion = contentVersion;
        this.language = language;
        this.code = code;
        this.status = Status.QUEUED;
        this.submittedAt = acceptedAt;
    }

    /**
     * 전체 테스트를 실행할 채점 작업 생성
     * @param memberId 제출한 회원 ID
     * @param exerciseId 조회 또는 실행할 과제 ID
     * @param contentVersion 조회 또는 실행할 콘텐츠 버전
     * @param language 구현 언어 코드
     * @param code 사용자가 작성한 코드 원본
     * @param acceptedAt 서버에서 제출을 접수한 시각
     * @return 새로 생성한 대기 작업
     */
    public static ExecutionJob createGrading(UUID memberId, String exerciseId, String contentVersion, String language, String code, Instant acceptedAt) {
        return new ExecutionJob(UUID.randomUUID(), memberId, exerciseId, contentVersion, language, code, acceptedAt);
    }

    /**
     * 진행 조회용 복사본을 만들어 저장 트랜잭션이 끝나기 전에 최종 상태가 노출되지 않도록 분리
     * @return 현재 접수 정보와 시작 시각
     */
    public ExecutionJob progressCopy() {
        ExecutionJob copy = new ExecutionJob(id, memberId, exerciseId, contentVersion, language, code, submittedAt);
        copy.status = status;
        copy.startedAt = startedAt;
        return copy;
    }

    /**
     * 작업 실행 시작
     */
    public void markRunning() {
        status = Status.RUNNING;
        startedAt = Instant.now();
    }

    /**
     * 컴파일 결과와 최종 상태 저장
     * @param preparation 직렬화한 컴파일 결과
     * @param environmentError 실행 환경 장애 발생 여부
     */
    public void complete(String preparation, boolean environmentError) {
        this.preparation = preparation;
        status = environmentError ? Status.FAILED : Status.COMPLETED;
        message = environmentError ? "실행 환경 장애로 작업을 완료하지 못했습니다." : null;
        completedAt = Instant.now();
    }

    /**
     * 서버 또는 실행 환경 장애로 작업 종료
     * @param message 작업 실패 사유
     */
    public void markFailed(String message) {
        status = Status.FAILED;
        this.message = message;
        completedAt = Instant.now();
    }
}
