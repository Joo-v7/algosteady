import { useEffect, useRef, useState } from 'react'
import { useLocation, useSearchParams } from 'react-router'
import { getExercises, getExerciseGroups } from '../../api/exercises'
import type { ExerciseSummary, ExerciseGroup } from '../../api/exercises'
import ExerciseCard from './ExerciseCard'
import Pagination from '../../components/Pagination'
import { getDailyLearning } from '../../api/learning'
import type { DailyLearning } from '../../api/learning'
import CatalogFilters from './CatalogFilters'

const pageSize = 9

function ExerciseListPage() {
    const [exercises, setExercises] = useState<ExerciseSummary[] | null>(null)
    const [exerciseGroups, setExerciseGroups] = useState<ExerciseGroup[]>([])
    const [error, setError] = useState('')
    const [dailyError, setDailyError] = useState('')
    const [dailyLearning, setDailyLearning] = useState<DailyLearning | null>(null)
    const [searchParams, setSearchParams] = useSearchParams()
    const location = useLocation()
    const categoryId = searchParams.get('category') ?? 'all'
    const group = exerciseGroups.find(item => item.id === categoryId)
    const keyword = searchParams.get('q') ?? ''
    const listHeading = useRef<HTMLHeadingElement>(null)

    useEffect(() => {
        const controller = new AbortController()

        // 추천 조회가 지연되거나 실패해도 일반 목록과 검색은 사용 가능
        getDailyLearning(controller.signal)
            .then(daily => {
                if (!controller.signal.aborted) {
                    setDailyLearning(daily)
                }
            })
            .catch(error => {
                if (!controller.signal.aborted) {
                    setDailyError(error.message)
                }
            })

        Promise.all([getExercises(controller.signal), getExerciseGroups(controller.signal)])
            .then(([result, groups]) => {
                if (!controller.signal.aborted) {
                    setExercises(result)
                    setExerciseGroups(groups)
                }
            })
            .catch(error => {
                if (!controller.signal.aborted) {
                    setError(error.message)
                }
            })

        return () => controller.abort()
    }, [])

    // 분류 링크로 진입하면 목록 로딩 후 검색 영역으로 이동
    useEffect(() => {
        if (exercises !== null && location.hash === '#catalog-heading') {
            listHeading.current?.scrollIntoView({ block: 'start' })
        }
    }, [exercises, location.hash])

    // URL에서 필터·페이지를 읽고 목록과 일일 추천을 별도로 계산
    const normalizedKeyword = keyword.trim().toLowerCase()
    const filtered = (exercises ?? []).filter(exercise => (!group || group.categories.includes(exercise.category))
        && exercise.title.toLowerCase().includes(normalizedKeyword))
    const totalPages = Math.max(1, Math.ceil(filtered.length / pageSize))
    const requestedPage = Number(searchParams.get('page') ?? '1')
    const validPage = Number.isInteger(requestedPage) && requestedPage > 0 ? requestedPage : 1
    const page = Math.min(validPage, totalPages)
    const visibleExercises = filtered.slice((page - 1) * pageSize, page * pageSize)
    const dailyExercise = exercises?.find(exercise => exercise.id === dailyLearning?.exerciseId)

    // 직접 입력한 페이지가 범위를 벗어나면 URL도 현재 페이지로 보정
    useEffect(() => {
        if (!exercises || error || !searchParams.has('page') || searchParams.get('page') === String(page)) {
            return
        }
        const params = new URLSearchParams(searchParams)
        params.set('page', String(page))
        setSearchParams(params, { replace: true })
    }, [exercises, error, page, searchParams, setSearchParams])

    // 입력 중에는 목록을 유지하고 조회 시 조건·첫 페이지 반영
    function handleSearch(categoryInput: string, query: string) {
        const params = new URLSearchParams(searchParams)
        if (categoryInput === 'all') {
            params.delete('category')
        } else {
            params.set('category', categoryInput)
        }
        if (query === '') {
            params.delete('q')
        } else {
            params.set('q', query)
        }
        params.delete('page')
        setSearchParams(params)
    }

    function handlePageChange(nextPage: number) {
        if (nextPage === page) {
            return
        }
        const params = new URLSearchParams(searchParams)
        params.set('page', String(nextPage))
        setSearchParams(params)
        listHeading.current?.scrollIntoView({ block: 'start' })
    }

    return (
        <main className="workspace home-workspace">
            {/* 로그인 여부와 무관한 오늘의 학습 추천 */}
            <section className="daily-learning" aria-labelledby="daily-learning-heading">
                <h1 id="daily-learning-heading" className="home-section-title">오늘의 학습</h1>
                {error && <p className="home-message" role="alert">{error}</p>}
                {!error && dailyError && <p className="home-message" role="alert">{dailyError}</p>}
                {!error && !dailyError && (!exercises || !dailyLearning) && <p className="home-message" role="status">오늘의 학습을 불러오는 중입니다.</p>}
                {dailyExercise && <ExerciseCard exercise={dailyExercise} featured dailyCompleted={dailyLearning?.completed} dailyAttempted={dailyLearning?.attempted} />}
                {!error && exercises?.length === 0 && <p className="home-message">등록된 학습이 없습니다.</p>}
            </section>

            {/* 분류·검색·페이지별 학습 목록 */}
            <section className="catalog-section" aria-labelledby="catalog-heading">
                <div className="catalog-toolbar">
                    <h2 id="catalog-heading" className="home-section-title" ref={listHeading}>학습 목록</h2>
                    <CatalogFilters
                        key={`${categoryId}:${keyword}`}
                        categoryId={categoryId}
                        keyword={keyword}
                        exerciseGroups={exerciseGroups}
                        onSearch={handleSearch}
                    />
                </div>
                {!error && exercises === null && <p className="home-message" role="status">학습 목록을 불러오는 중입니다.</p>}
                {!error && exercises !== null && filtered.length === 0 && <p className="home-message" role="status">검색 결과가 없습니다.</p>}
                <div className="exercise-list" aria-label="학습 카드">
                    {visibleExercises.map(exercise => <ExerciseCard exercise={exercise} key={exercise.id} />)}
                </div>
                {!error && (
                    <Pagination label="학습 목록 페이지" page={page} totalPages={totalPages} onPageChange={handlePageChange} />
                )}
            </section>

        </main>
    )
}

export default ExerciseListPage
