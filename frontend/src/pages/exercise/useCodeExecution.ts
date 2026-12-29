import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router'
import { ApiError } from '../../api/client'
import type { ExerciseDetails } from '../../api/exercises'
import { createRun, getJob } from '../../api/runs'
import type { ExecutionResult, Job } from '../../api/runs'
import { createSubmission } from '../../api/submissions'

type RequestKind = ExecutionResult['kind']

type ExecutionRequest =
    | { kind: 'RUN', exampleId: string }
    | { kind: 'GRADING' }

function readLastSubmission(key: string | null) {
    if (!key) {
        return null
    }
    try {
        return localStorage.getItem(key)
    } catch {
        return null
    }
}

export function useCodeExecution(exercise: ExerciseDetails, memberId: string | undefined, languageChanging: boolean) {
    const navigate = useNavigate()
    const { id, version, language } = exercise
    const storageKey = memberId ? `algosteady:${id}:${version}:${language}:member:${memberId}:last-grading-job` : null
    const [jobId, setJobId] = useState(() => readLastSubmission(storageKey))
    const [kind, setKind] = useState<RequestKind>(jobId ? 'GRADING' : 'RUN')
    const [gradingJob, setGradingJob] = useState<Job | null>(null)
    const [exampleResult, setExampleResult] = useState<ExecutionResult | null>(null)
    const [error, setError] = useState('')
    const [gradingError, setGradingError] = useState('')
    const [submissionError, setSubmissionError] = useState('')
    const [storageError, setStorageError] = useState('')
    const [sending, setSending] = useState(false)
    const request = useRef<AbortController | null>(null)
    const busy = sending || jobId !== null

    // 탭 전환에는 작업을 유지하고 과제나 언어를 떠날 때만 전송 중단
    useEffect(() => {
        return () => request.current?.abort()
    }, [])

    // 제출만 진행 상태를 조회하며, 다음 조회는 직전 응답 이후에 예약
    useEffect(() => {
        if (!jobId || languageChanging) {
            return
        }
        const controller = new AbortController()
        const { signal } = controller
        let timer: ReturnType<typeof setTimeout> | undefined

        async function poll(submissionId: string) {
            try {
                const result = await getJob(submissionId, signal)
                if (signal.aborted) {
                    return
                }
                if (result.kind !== 'GRADING' || result.exerciseId !== id || result.contentVersion !== version || result.language !== language) {
                    throw new Error('현재 실습과 제출 정보가 다릅니다.')
                }
                setGradingJob(result)
                if (result.status === 'COMPLETED' || result.status === 'FAILED') {
                    setJobId(null)
                    return
                }
                timer = setTimeout(() => void poll(submissionId), 500)
            } catch (cause) {
                if (signal.aborted) {
                    return
                }
                if (cause instanceof ApiError && cause.status === 401) {
                    window.location.assign('/login')
                    return
                }
                const message = cause instanceof Error ? cause.message : '작업 결과를 조회하지 못했습니다.'
                setError(message)
                setGradingError(`제출 결과를 조회하지 못했습니다. ${message}`)
                setJobId(null)

                // 통신 오류는 새로고침으로 재시도할 수 있도록 복구 ID 유지
                if (cause instanceof ApiError && cause.status === 404 && storageKey) {
                    setGradingJob(null)
                    try {
                        if (localStorage.getItem(storageKey) === submissionId) {
                            localStorage.removeItem(storageKey)
                        }
                    } catch {
                        setStorageError('없는 작업의 복구 ID를 브라우저에서 지우지 못했습니다.')
                    }
                }
            }
        }

        void poll(jobId)
        return () => {
            controller.abort()
            clearTimeout(timer)
        }
    }, [jobId, id, version, language, storageKey, languageChanging])

    async function execute(action: ExecutionRequest, code: string) {
        if (busy || languageChanging) {
            return
        }

        const controller = new AbortController()
        request.current = controller
        const { signal } = controller
        const source = { exerciseId: id, contentVersion: version, language, code }
        setSending(true)
        setKind(action.kind)
        setError('')
        setSubmissionError('')
        setExampleResult(null)

        try {
            // 예제 실행은 마지막 제출의 기준별 결과를 유지
            if (action.kind === 'RUN') {
                const { exampleId } = action
                const response = await createRun({ ...source, exampleId }, signal)
                if (!signal.aborted) {
                    setExampleResult({
                        kind: 'RUN',
                        code,
                        language,
                        exampleId,
                        status: 'COMPLETED',
                        preparation: response.preparation,
                        tests: [response.test],
                        criteria: [],
                        message: null
                    })
                }
                return
            }

            if (!memberId || !storageKey) {
                navigate('/login')
                return
            }

            // 접수에 성공한 뒤에만 기존 채점 결과와 복구 ID를 교체
            const response = await createSubmission(source, memberId, signal)
            if (signal.aborted) {
                return
            }
            setGradingJob(null)
            setGradingError('')
            setStorageError('')
            setJobId(response.jobId)
            try {
                localStorage.setItem(storageKey, response.jobId)
            } catch {
                setStorageError('마지막 작업 ID를 저장하지 못했습니다. 새로고침 후 자동 복구할 수 없습니다.')
            }
        } catch (cause) {
            if (signal.aborted) {
                return
            }
            if (cause instanceof ApiError && cause.status === 401) {
                window.location.assign('/login')
                return
            }
            const message = cause instanceof Error ? cause.message : '실행 요청을 보내지 못했습니다.'
            if (action.kind === 'GRADING') {
                setSubmissionError(`제출 요청에 실패했습니다. ${message}`)
                return
            }
            setError(message)
        } finally {
            if (!signal.aborted) {
                setSending(false)
            }
        }
    }

    let result = kind === 'RUN' ? exampleResult : gradingJob
    if (sending) {
        result = null
    }
    return { execute, kind, busy, result, error, gradingJob, gradingError, submissionError, storageError }
}
