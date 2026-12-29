import { useCallback, useEffect, useState } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import { getExercise } from '../../api/exercises'
import LanguageSelect from '../../components/LanguageSelect'
import { isLanguage } from '../../presentation/languagePresentation'
import { useSubmissions } from './useSubmissions'
import SubmissionHistory from '../../components/SubmissionHistory'

export default function SubmissionListPage() {
    const { exerciseId = '' } = useParams()
    return <ExerciseHistory key={exerciseId} exerciseId={exerciseId} />
}

function ExerciseHistory({ exerciseId }: { exerciseId: string }) {
    const [searchParams, setSearchParams] = useSearchParams()
    const requestedLanguage = searchParams.get('language') ?? ''
    const language = isLanguage(requestedLanguage) ? requestedLanguage : ''
    const requestedPage = Number(searchParams.get('page') ?? 0)
    const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
    const [title, setTitle] = useState<string | null>(null)
    const [error, setError] = useState('')

    // 과제 제목은 언어 필터와 페이지 전환 시 다시 조회하지 않음
    useEffect(() => {
        const controller = new AbortController()
        getExercise(exerciseId, controller.signal)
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
    }, [exerciseId])

    const changePage = useCallback((nextPage: number, replace = false) => {
        const params = new URLSearchParams(searchParams)
        params.set('page', String(nextPage))
        setSearchParams(params, { replace })
    }, [searchParams, setSearchParams])

    const history = useSubmissions({ exerciseId, language }, page, changePage)
    const detailQuery = new URLSearchParams()
    if (language) {
        detailQuery.set('language', language)
    }
    detailQuery.set('page', String(page))

    function changeLanguage(nextLanguage: string) {
        setSearchParams(nextLanguage ? { language: nextLanguage } : {})
    }

    const exerciseUrl = `/exercises/${exerciseId}`
    const languageQuery = language ? `language=${encodeURIComponent(language)}` : ''

    return (
        <main className="workspace">
            <div className="breadcrumb">
                <Link to="/exercises">학습 목록</Link> <span>/</span>
                <Link to={{ pathname: exerciseUrl, search: languageQuery }}>{title ?? exerciseId}</Link> <span>/</span> 제출 기록
            </div>
            <section className="exercise-heading submission-heading">
                <div>
                    <h1>{title ?? '실습'} · 제출 기록</h1>
                    <p>채점이 끝난 제출만 표시합니다.</p>
                </div>
                <Link className="primary-button" to={{ pathname: exerciseUrl, search: languageQuery ? `tab=training&${languageQuery}` : 'tab=training' }}>실습하기</Link>
            </section>
            {error && <p role="alert">{error}</p>}
            <section className="submission-history">
                <div className="panel-heading">
                    <div>
                        {history.submissions && (
                            <h2 className="submission-count">제출 <strong>{history.submissions.totalElements}</strong>건</h2>
                        )}
                    </div>
                    <LanguageSelect label="제출 언어" value={language} includeAll onChange={changeLanguage} />
                </div>
                <div className="panel history-panel">
                    <SubmissionHistory {...history} onPageChange={changePage} detailSearch={detailQuery.toString()} />
                </div>
            </section>
        </main>
    )
}
