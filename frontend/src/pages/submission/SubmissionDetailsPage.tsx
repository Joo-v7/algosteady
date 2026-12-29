import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import { getSubmission } from '../../api/submissions'
import { ApiError } from '../../api/client'
import type { SubmissionDetails } from '../../api/submissions'
import ExecutionResultPanel from '../../components/ExecutionResultPanel'
import { getLanguageName } from '../../presentation/languagePresentation'
import SubmissionCriteria from './SubmissionCriteria'

function SubmissionDetailsPage() {
    const { submissionId } = useParams()
    const [searchParams] = useSearchParams()
    const [submission, setSubmission] = useState<SubmissionDetails | null>(null)
    const [error, setError] = useState('')

    // 저장된 제출 원본과 최종 결과 조회
    useEffect(() => {
        const controller = new AbortController()

        async function loadSubmission() {
            try {
                const result = await getSubmission(submissionId ?? '', controller.signal)
                if (controller.signal.aborted) {
                    return
                }
                setSubmission(result)
                setError('')
            } catch (error) {
                if (!controller.signal.aborted) {
                    if (error instanceof ApiError && error.status === 401) {
                        window.location.assign('/login')
                        return
                    }
                    setError(error instanceof Error ? error.message : '제출 상세를 조회하지 못했습니다.')
                }
            }
        }

        void loadSubmission()

        return () => {
            controller.abort()
        }
    }, [submissionId])

    if (!submission || submission.submissionId !== submissionId || error) {
        return (
            <main className="workspace">
                <section className="panel unavailable-page">
                    <h1>{error || '제출 기록을 불러오는 중입니다.'}</h1>
                    <Link className="primary-button" to="/exercises">학습 목록으로</Link>
                </section>
            </main>
        )
    }

    const job = submission.job
    const exerciseUrl = `/exercises/${submission.exerciseId}`
    const languageQuery = new URLSearchParams({ language: submission.language })

    // 달력에서 연 상세도 해당 과제의 제출 목록으로 연결
    const historyQuery = new URLSearchParams()
    for (const key of ['language', 'page']) {
        const value = searchParams.get(key)
        if (value) {
            historyQuery.set(key, value)
        }
    }

    return (
        <main className="workspace">
            <div className="breadcrumb">
                <Link to="/exercises">학습 목록</Link> <span>/</span>
                <Link to={{ pathname: exerciseUrl, search: languageQuery.toString() }}>{job.exerciseTitle}</Link> <span>/</span>
                <Link to={{ pathname: `${exerciseUrl}/submissions`, search: historyQuery.toString() }}>제출 기록</Link> <span>/</span> 상세
            </div>
            <section className="exercise-heading">
                <div>
                    <h1>{job.exerciseTitle} · 제출 상세</h1>
                    <p><time dateTime={submission.submittedAt}>{new Date(submission.submittedAt).toLocaleString('ko-KR', { timeZone: 'Asia/Seoul' })}</time> · {getLanguageName(submission.language)}</p>
                </div>
            </section>
            <section className="panel history-panel">
                <h2>제출 코드</h2>
                <pre className="submission-code">{submission.code}</pre>
            </section>
            <ExecutionResultPanel variant="history" job={job} kind="GRADING" />
            <SubmissionCriteria job={job} />
        </main>
    )
}

export default SubmissionDetailsPage
