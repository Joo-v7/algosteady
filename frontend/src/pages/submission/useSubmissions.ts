import { useEffect, useState } from 'react'
import { ApiError } from '../../api/client'
import { getDailySubmissions, getSubmissions } from '../../api/submissions'
import type { SubmissionPage } from '../../api/submissions'

type SubmissionFilter = { exerciseId: string, language: string } | { learningDate: string }

interface SubmissionResult {
    key: string
    submissions: SubmissionPage | null
    error: string
}

// 필터나 페이지가 바뀌면 이전 요청을 취소하고 새 조건의 응답만 표시
export function useSubmissions(filter: SubmissionFilter, page: number, onPageChange: (page: number, replace?: boolean) => void) {
    const byDate = 'learningDate' in filter
    const target = byDate ? filter.learningDate : filter.exerciseId
    const language = byDate ? '' : filter.language
    const [result, setResult] = useState<SubmissionResult | null>(null)
    const [retryCount, setRetryCount] = useState(0)
    const key = JSON.stringify([byDate, target, language, page, retryCount])

    useEffect(() => {
        const controller = new AbortController()

        async function loadSubmissions() {
            try {
                let result: SubmissionPage
                if (byDate) {
                    result = await getDailySubmissions(target, page, controller.signal)
                } else {
                    result = await getSubmissions(target, page, controller.signal, language)
                }
                if (controller.signal.aborted) {
                    return
                }

                // 주소의 페이지가 범위를 벗어나면 마지막 페이지로 이동
                const lastPage = Math.max(0, result.totalPages - 1)
                if (page > lastPage) {
                    onPageChange(lastPage, true)
                    return
                }
                setResult({ key, submissions: result, error: '' })
            } catch (cause) {
                if (controller.signal.aborted) {
                    return
                }
                if (cause instanceof ApiError && cause.status === 401) {
                    window.location.assign('/login')
                    return
                }
                const error = cause instanceof Error ? cause.message : '제출 기록을 조회하지 못했습니다.'
                setResult({ key, submissions: null, error })
            }
        }

        void loadSubmissions()
        return () => controller.abort()
    }, [key, byDate, target, language, page, onPageChange])

    const current = result?.key === key ? result : null
    return {
        submissions: current?.submissions ?? null,
        error: current?.error ?? '',
        onRetry: () => setRetryCount(count => count + 1)
    }
}
