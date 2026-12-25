import { requestApi } from './client.ts'
import type { ExpectedOutput } from './exercises.ts'

export interface RunRequest {
    exerciseId: string
    contentVersion: string
    language: string
    code: string
    exampleId: string
}

// 제출에만 작업 ID가 있고 예제 결과는 화면을 떠나면 사라진다.
export interface Job extends ExecutionResult {
    jobId: string
    exerciseId: string
    exerciseTitle: string
    contentVersion: string
    kind: 'GRADING'
}

export interface ExecutionResult {
    language: string
    code: string
    exampleId: string | null
    kind: 'RUN' | 'GRADING'
    criteria: {
        criterionId: string
        title: string
        description: string
        status: 'PENDING' | 'RUNNING' | 'PASSED' | 'FAILED' | 'UNAVAILABLE'
        totalTests: number
        completedTests: number
        passedTests: number
    }[]
    status: 'QUEUED' | 'RUNNING' | 'COMPLETED' | 'FAILED'
    preparation: {
        status: string
        stdout: string
        stderr: string
        exitCode: number | null
        message: string | null
    } | null
    tests: {
        testId: string
        criterionId: string
        description: string
        input: string
        expected: ExpectedOutput
        actual: {
            status: string
            stdout: string
            stderr: string
            exitCode: number | null
            executionTimeNanos: number | null
            message: string | null
        }
        passed: boolean
    }[]
    message: string | null
}

export interface RunResponse {
    preparation: NonNullable<ExecutionResult['preparation']>
    test: ExecutionResult['tests'][number]
}

export function createRun(request: RunRequest, signal: AbortSignal) {
    return requestApi<RunResponse>('/api/runs', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(request),
        signal,
    })
}

export function getJob(id: string, signal: AbortSignal) {
    return requestApi<Job>(`/api/jobs/${encodeURIComponent(id)}`, { signal })
}
