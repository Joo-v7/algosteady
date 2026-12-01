package com.algosteady.exercise.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * 버전별 콘텐츠 원본
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "exercise_content")
public class ExerciseContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String exerciseId;

    @Column(nullable = false)
    private String contentVersion;

    @Column(nullable = false)
    private int displayOrder;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private String snapshot;

    @Column(nullable = false)
    private Instant createdAt;

    private ExerciseContent(String exerciseId, String contentVersion, String snapshot, int displayOrder) {
        this.exerciseId = exerciseId;
        this.contentVersion = contentVersion;
        this.snapshot = snapshot;
        this.displayOrder = displayOrder;
        this.createdAt = Instant.now();
    }

    /**
     * 검증한 콘텐츠를 새 버전으로 생성
     * @param exerciseId 조회 또는 실행할 과제 ID
     * @param contentVersion 조회 또는 실행할 콘텐츠 버전
     * @param snapshot 버전별 과제 정보와 언어별 소스 스냅샷
     * @param displayOrder 분류 내 실습 표시 순서
     * @return 새로 생성한 콘텐츠 버전
     */
    public static ExerciseContent create(String exerciseId, String contentVersion, String snapshot, int displayOrder) {
        return new ExerciseContent(exerciseId, contentVersion, snapshot, displayOrder);
    }

    /**
     * 채점 원본과 별도로 목록 표시 순서 변경
     * @param displayOrder 분류 내 실습 표시 순서
     */
    public void updateDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }
}
