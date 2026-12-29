import { requestApi } from './client.ts'
import type { Job } from './runs'

export interface SubmissionRequest {
    exerciseId: string
    contentVersion: string
    language: string
    code: string
}

export function createSubmission(request: SubmissionRequest, memberId: string, signal: AbortSignal) {
    return requestApi<{
        submissionId: string
        jobId: string
    }>('/api/submissions', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-Expected-Member-Id': memberId },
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
        exerciseTitle: string
        preparationStatus: string | null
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

export function getSubmissions(exerciseId: string, page: number, signal: AbortSignal, language = '') {
    const query = new URLSearchParams({ exerciseId })
    if (language) {
        query.set('language', language)
    }
    query.set('page', String(page))
    return requestApi<SubmissionPage>(`/api/submissions?${query}`, { signal })
}

export function getDailySubmissions(learningDate: string, page: number, signal: AbortSignal) {
    const query = new URLSearchParams({ learningDate, page: String(page) })
    return requestApi<SubmissionPage>(`/api/submissions?${query}`, { signal })
}

export function getSubmission(id: string, signal: AbortSignal) {
    return requestApi<SubmissionDetails>(`/api/submissions/${encodeURIComponent(id)}`, { signal })
}
