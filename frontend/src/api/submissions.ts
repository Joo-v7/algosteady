import { requestApi } from './client.ts'
import type { Job } from './runs'

export interface SubmissionRequest {
    exerciseId: string
    contentVersion: string
    language: string
    code: string
}

export function createSubmission(request: SubmissionRequest, signal: AbortSignal) {
    return requestApi<{
        submissionId: string
        jobId: string
    }>('/api/submissions', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(request),
        signal,
    })
}

type SubmissionStatus = Extract<Job['status'], 'COMPLETED' | 'FAILED'>

export interface SubmissionSummary {
    submissionId: string
    exerciseId: string
    contentVersion: string
    language: string
    submittedAt: string
    job: {
        jobId: string
        status: SubmissionStatus
        passedCriteria: number
        totalCriteria: number
    }
}

export interface SubmissionPage {
    content: SubmissionSummary[]
    page: number
    size: number
    totalElements: number
    totalPages: number
}

export interface SubmissionDetails {
    submissionId: string
    exerciseId: string
    contentVersion: string
    language: string
    code: string
    submittedAt: string
    job: Job & { status: SubmissionStatus }
}

export function getSubmissions(exerciseId: string, page: number, signal: AbortSignal, language = 'c') {
    return requestApi<SubmissionPage>(`/api/submissions?exerciseId=${encodeURIComponent(exerciseId)}&language=${encodeURIComponent(language)}&page=${page}`, { signal })
}

export function getSubmission(id: string, signal: AbortSignal) {
    return requestApi<SubmissionDetails>(`/api/submissions/${encodeURIComponent(id)}`, { signal })
}
