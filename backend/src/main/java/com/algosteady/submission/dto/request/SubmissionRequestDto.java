package com.algosteady.submission.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 채점할 실습·언어 및 코드
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SubmissionRequestDto {

    /** 실습 ID */
    @NotBlank(message = "exerciseId 값은 필수입니다.")
    private String exerciseId;
    /** 콘텐츠 버전 */
    @NotBlank(message = "contentVersion 값은 필수입니다.")
    private String contentVersion;
    /** 구현 언어 코드 */
    @NotBlank(message = "language 값은 필수입니다.")
    private String language;
    /** 전체 테스트로 채점할 코드 */
    @NotBlank(message = "code 값은 필수입니다.")
    @Pattern(regexp = "[^\\x00\\p{Cs}]*", message = "코드에 널 문자나 잘못된 유니코드 문자가 포함되어 있습니다.")
    private String code;
}
