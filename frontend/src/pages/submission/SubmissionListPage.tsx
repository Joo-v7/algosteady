import { useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import { ApiError } from '../../api/client'
import { getExercise } from '../../api/exercises'
import { getSubmissions } from '../../api/submissions'
import type { SubmissionPage } from '../../api/submissions'
import Pagination from '../../components/Pagination'

const jobLabels = {
    COMPLETED: '채점 완료',
    FAILED: '작업 실패'
}

export default function SubmissionListPage() {
    const { exerciseId = '' } = useParams()
    const [searchParams] = useSearchParams()
    const language = searchParams.get('language') ?? 'c'
    const requestedPage = Number(searchParams.get('page') ?? 0)
    const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0

    return (
        <ExerciseHistory
            key={`${exerciseId}:${language}`}
            exerciseId={exerciseId}
            language={language}
            page={page}
        />
    )
}

interface HistoryProps {
    exerciseId: string
    language: string
    page: number
}

// 페이지 번호만 바뀔 때는 과제 본문을 다시 요청하지 않음
function ExerciseHistory({ exerciseId, language, page }: HistoryProps) {
    const [title, setTitle] = useState<string | null>(null)
    const [error, setError] = useState('')

    useEffect(() => {
        const controller = new AbortController()
        getExercise(exerciseId, controller.signal, language)
            .then(exercise => {
                if (!controller.signal.aborted) {
                    setTitle(exercise.title)
                }
            })
            .catch(cause => {
                if (!controller.signal.aborted) {
                    setError(cause.message)
                }
            })
        return () => controller.abort()
    }, [exerciseId, language])

    return (
        <main className="workspace">
            <div className="breadcrumb">
                <Link to="/exercises">학습 목록</Link> <span>/</span>
                <Link to={`/exercises/${exerciseId}?language=${language}`}>{title ?? exerciseId}</Link> <span>/</span> 제출 기록
            </div>
            <section className="exercise-heading">
                <div>
                    <h1>{title ?? '실습'} · 제출 기록</h1>
                    <p>{language === 'python' ? 'Python' : 'C'} · 채점이 끝난 제출만 표시합니다.</p>
                </div>
                <Link className="primary-button" to={`/exercises/${exerciseId}?tab=training&language=${language}`}>실습하기</Link>
            </section>
            {!title && !error && <p role="status">제출 기록을 불러오는 중입니다.</p>}
            {error && <p role="alert">{error}</p>}
            {title && (
                <SubmissionHistory
                    key={page}
                    exerciseId={exerciseId}
                    language={language}
                    page={page}
                />
            )}
        </main>
    )
}

function SubmissionHistory({ exerciseId, language, page }: HistoryProps) {
    const [, setSearchParams] = useSearchParams()
    const [submissions, setSubmissions] = useState<SubmissionPage | null>(null)
    const [error, setError] = useState('')

    useEffect(() => {
        const controller = new AbortController()

        async function loadSubmissions() {
            try {
                const result = await getSubmissions(exerciseId, page, controller.signal, language)
                if (controller.signal.aborted) {
                    return
                }
                const lastPage = Math.max(0, result.totalPages - 1)
                if (page > lastPage) {
                    setSearchParams({ language, page: String(lastPage) }, { replace: true })
                    return
                }
                setSubmissions(result)
            } catch (cause) {
                if (controller.signal.aborted) {
                    return
                }
                if (cause instanceof ApiError && cause.status === 401) {
                    window.location.assign('/login')
                    return
                }
                setError(cause instanceof Error ? cause.message : '제출 기록을 조회하지 못했습니다.')
            }
        }

        void loadSubmissions()
        return () => controller.abort()
    }, [exerciseId, language, page, setSearchParams])

    if (error) {
        return <p role="alert">{error}</p>
    }
    if (!submissions) {
        return <p role="status">제출 기록을 불러오는 중입니다.</p>
    }

    return (
        <section className="panel history-panel">
            <h2>제출 {submissions.totalElements}건</h2>
            {submissions.content.length === 0 ? <p>제출 기록이 없습니다.</p> : (
                <div className="history-table-scroll">
                    <table className="history-table">
                        <thead>
                            <tr>
                                <th>제출 시각</th>
                                <th>상태</th>
                                <th>통과 기준</th>
                                <th>상세</th>
                            </tr>
                        </thead>
                        <tbody>
                            {submissions.content.map(submission => (
                                <tr key={submission.submissionId}>
                                    <td><SubmissionTime value={submission.submittedAt} /></td>
                                    <td>{jobLabels[submission.job.status]}</td>
                                    <td>{submission.job.passedCriteria} / {submission.job.totalCriteria}</td>
                                    <td>
                                        <Link to={`/submissions/${submission.submissionId}?language=${language}&page=${submissions.page}`}>
                                            상세<span className="detail-label"> 보기</span>
                                        </Link>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
            <Pagination
                label="제출 기록 페이지"
                page={submissions.page + 1}
                totalPages={submissions.totalPages}
                onPageChange={number => setSearchParams({ language, page: String(number - 1) })}
            />
        </section>
    )
}

function SubmissionTime({ value }: { value: string }) {
    const date = new Date(value)
    return (
        <time dateTime={value}>
            {date.toLocaleDateString('ko-KR')}{' '}
            <span>{date.toLocaleTimeString('ko-KR', { hour12: false })}</span>
        </time>
    )
}
