package com.algosteady.submission.controller;

import com.algosteady.submission.dto.request.SubmissionRequestDto;
import com.algosteady.submission.dto.response.SubmissionDetailsResponseDto;
import com.algosteady.submission.dto.response.SubmissionPageResponseDto;
import com.algosteady.submission.dto.response.SubmissionResponseDto;
import com.algosteady.submission.service.SubmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.UUID;

/**
 * 제출 등록 및 기록 조회 API
 *
 * @author Joo
 * @since 2026.11
 */
@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    /**
     * 제출을 공용 대기열에 접수하고 채점 작업 ID 반환
     * @param principal 인증된 OAuth 회원
     * @param expectedMemberId 실습 화면의 회원 ID, 생략 시 세션만 사용
     * @param request 실습 ID, 콘텐츠 버전, 언어 및 채점할 코드
     * @return 등록된 제출 ID와 채점 작업 ID
     */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SubmissionResponseDto register(@AuthenticationPrincipal OAuth2User principal, @RequestHeader(value = "X-Expected-Member-Id", required = false) UUID expectedMemberId, @Valid @RequestBody SubmissionRequestDto request) {
        UUID memberId = UUID.fromString(principal.getName());
        if (expectedMemberId != null && !memberId.equals(expectedMemberId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "로그인 계정이 변경되었습니다. 다시 확인해 주세요.");
        }
        return submissionService.register(memberId, request);
    }

    /**
     * 과제별 또는 학습 날짜별 제출 목록을 페이지로 조회
     * @param principal 인증된 OAuth 회원
     * @param exerciseId 과제별 조회 대상 ID
     * @param learningDate 날짜별 조회 대상 학습일
     * @param language 과제별 언어 필터, 생략하면 전체
     * @param page 0부터 시작하는 페이지 번호
     * @param size 한 페이지에 조회할 제출 수
     * @return 제출 목록과 페이지 정보
     */
    @GetMapping
    public SubmissionPageResponseDto findAll(@AuthenticationPrincipal OAuth2User principal, @RequestParam(required = false) String exerciseId, @RequestParam(required = false) LocalDate learningDate, @RequestParam(required = false) String language, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return submissionService.findAll(UUID.fromString(principal.getName()), exerciseId, learningDate, language, page, size);
    }

    /**
     * 제출 원본과 채점 상세 조회
     * @param principal 인증된 OAuth 회원
     * @param id 조회할 제출 ID
     * @return 제출 원본과 연결된 채점 결과
     */
    @GetMapping("/{id}")
    public SubmissionDetailsResponseDto findById(@AuthenticationPrincipal OAuth2User principal, @PathVariable UUID id) {
        return submissionService.findById(UUID.fromString(principal.getName()), id);
    }
}
