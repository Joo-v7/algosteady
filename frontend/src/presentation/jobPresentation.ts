import type { ExecutionResult } from '../api/runs.ts'
import type { SubmissionSummary } from '../api/submissions.ts'

export const criterionLabels = {
    PENDING: '대기',
    RUNNING: '채점 중',
    PASSED: '통과',
    FAILED: '실패',
    UNAVAILABLE: '검사 불가'
}

const submissionTimeFormatter = new Intl.DateTimeFormat('ko-KR', {
    timeZone: 'Asia/Seoul',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23'
})

// 브라우저 시간대와 관계없이 두 제출 목록에 한국 시각을 분 단위로 표시
export function formatSubmissionTime(submittedAt: string) {
    const parts = submissionTimeFormatter.formatToParts(new Date(submittedAt))
    const { year, month, day, hour, minute } = Object.fromEntries(parts.map(part => [part.type, part.value]))
    return `${year}. ${month}. ${day}. ${hour}:${minute}`
}

// 제출 목록과 상세에서 채점 장애·준비 실패를 정오답보다 먼저 표시
export function getGradingLabel(language: string, preparationStatus: string | null | undefined, gradingError: boolean, wrongAnswer: boolean) {
    if (gradingError || preparationStatus === 'ENVIRONMENT_ERROR') {
        return '채점 오류'
    }
    if (preparationStatus && preparationStatus !== 'SUCCEEDED') {
        return language === 'python' ? '문법 오류' : '컴파일 오류'
    }
    return wrongAnswer ? '오답' : '정답'
}

// 목록에서는 상세 테스트 대신 서버에서 집계한 기준 수로 판정
export function getSubmissionVerdict({ language, job }: SubmissionSummary) {
    const gradingError = job.status === 'FAILED' || job.totalCriteria === 0
    const allPassed = job.passedCriteria === job.totalCriteria
    const label = getGradingLabel(language, job.preparationStatus, gradingError, !allPassed)
    const correct = !gradingError && allPassed && (!job.preparationStatus || job.preparationStatus === 'SUCCEEDED')
    return { label, correct }
}

// 실습·제출 상세의 공통 결과 문구와 실행 시간 계산
export function getJobPresentation(job: ExecutionResult | null, kind: ExecutionResult['kind'], pending = false, error = '') {
    const resultKind = job?.kind ?? kind
    const resultPending = (pending || job?.status === 'QUEUED' || job?.status === 'RUNNING') && !error
    // 미실행 테스트를 제외한 판정 대상 선택
    const resultTests = job?.tests.filter(test => test.actual.status !== 'NOT_EXECUTED') ?? []
    const preparation = job?.preparation
    const compilationFailed = preparation != null && preparation.status !== 'SUCCEEDED'
    const jobFailed = Boolean(error || !job || job.status === 'FAILED')
    const resultError = Boolean(jobFailed || compilationFailed
        || job?.criteria.some(criterion => criterion.status === 'UNAVAILABLE')
        || resultTests.some(test => test.actual.status !== 'COMPLETED'))
    const resultFailed = Boolean(job?.criteria.some(criterion => criterion.status === 'FAILED') || resultTests.some(test => !test.passed))

    // 진행 상태와 오류 여부에 따른 결과 색상 구분
    let resultStatus = 'passed'
    if (resultPending) {
        resultStatus = 'pending'
    } else if (resultError || resultFailed) {
        resultStatus = 'failed'
    }

    // 실행·제출 구분 및 오류 우선순위에 따른 결과 문구 결정
    let resultLabel: string
    if (resultPending) {
        resultLabel = resultKind === 'GRADING' ? '채점 중…' : '실행 중…'
    } else {
        switch (resultKind) {
            case 'GRADING': {
                // 시간 초과처럼 오답 판정이 가능한 실행 오류는 채점 장애에서 제외
                const unavailable = resultError && !compilationFailed && !resultFailed
                resultLabel = getGradingLabel(job?.language ?? '', preparation?.status, jobFailed || unavailable, resultFailed)
                break
            }
            case 'RUN':
                if (resultError) {
                    resultLabel = '오류'
                } else if (resultFailed) {
                    resultLabel = '불일치'
                } else {
                    resultLabel = '정상'
                }
                break
        }
    }

    // 측정된 테스트 실행 시간의 초 단위 합산
    let totalNanos: number | null = null
    for (const test of resultTests) {
        const nanos = test.actual.executionTimeNanos
        if (nanos != null) {
            totalNanos = (totalNanos ?? 0) + nanos
        }
    }
    const executionSeconds = totalNanos === null ? null : totalNanos / 1_000_000_000
    const failedTest = resultTests.find(test => !test.passed)

    return {
        resultKind,
        resultPending,
        resultTests,
        preparation,
        compilationFailed,
        resultStatus,
        resultLabel,
        executionSeconds,
        failedTest
    }
}
