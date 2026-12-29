import { useEffect, useRef, useState } from 'react'
import type { KeyboardEvent } from 'react'
import { Link, useParams, useSearchParams } from 'react-router'
import type { Member } from '../../api/auth'
import { getExercise, getExerciseGroups } from '../../api/exercises'
import type { ExerciseDetails, ExerciseGroup } from '../../api/exercises'
import LanguageSelect from '../../components/LanguageSelect'
import { getExercisePresentation } from '../../presentation/exercisePresentation'
import { formatLanguageStandard, isLanguage } from '../../presentation/languagePresentation'
import ExerciseWorkspace from './ExerciseWorkspace'

export default function ExercisePage({ member }: { member: Member | null }) {
    const { exerciseId = '' } = useParams()
    return <ExerciseContent key={exerciseId} exerciseId={exerciseId} member={member} />
}

interface ExerciseContentProps {
    exerciseId: string
    member: Member | null
}

function ExerciseContent({ exerciseId, member }: ExerciseContentProps) {
    const [searchParams, setSearchParams] = useSearchParams()
    const requestedLanguage = searchParams.get('language') ?? 'c'
    const language = isLanguage(requestedLanguage) ? requestedLanguage : 'c'
    const activeTab = searchParams.get('tab') === 'training' ? 'training' : 'learning'
    const learningTab = useRef<HTMLButtonElement>(null)
    const practiceTab = useRef<HTMLButtonElement>(null)
    const [exercise, setExercise] = useState<ExerciseDetails | null>(null)
    const [exerciseGroups, setExerciseGroups] = useState<ExerciseGroup[]>([])
    const [groupError, setGroupError] = useState('')
    const [failure, setFailure] = useState<{
        language: string
        message: string
    } | null>(null)
    const [retryCount, setRetryCount] = useState(0)
    const [stepIndex, setStepIndex] = useState(0)
    const contentError = failure?.language === language ? failure.message : ''

    // 분류 목록은 언어 전환과 별도로 조회
    useEffect(() => {
        const controller = new AbortController()
        getExerciseGroups(controller.signal)
            .then(groups => {
                if (!controller.signal.aborted) {
                    setExerciseGroups(groups)
                }
            })
            .catch(error => {
                if (!controller.signal.aborted) {
                    setGroupError(error.message)
                }
            })
        return () => controller.abort()
    }, [])

    // 새 언어의 콘텐츠가 준비될 때까지 기존 화면과 시각화 단계 유지
    useEffect(() => {
        const controller = new AbortController()
        getExercise(exerciseId, controller.signal, language)
            .then(content => {
                if (controller.signal.aborted) {
                    return
                }
                setExercise(content)
                setFailure(null)
                setStepIndex(index => Math.min(index, content.learning.steps.length - 1))
            })
            .catch(error => {
                if (!controller.signal.aborted) {
                    setFailure({ language, message: error.message })
                }
            })
        return () => controller.abort()
    }, [exerciseId, language, retryCount])

    function retryContent() {
        setFailure(null)
        setRetryCount(count => count + 1)
    }

    // 학습·실습 탭 선택을 URL에 반영
    function handleTabChange(tab: 'learning' | 'training') {
        const params = new URLSearchParams(searchParams)
        if (tab === 'training') {
            params.set('tab', 'training')
        } else {
            params.delete('tab')
        }
        setSearchParams(params)
    }

    function handleTabKeyDown(event: KeyboardEvent<HTMLDivElement>) {
        if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') {
            return
        }
        event.preventDefault()
        const nextTab = activeTab === 'learning' ? 'training' : 'learning'
        const target = nextTab === 'learning' ? learningTab : practiceTab
        target.current?.focus()
        handleTabChange(nextTab)
    }

    function handleLanguageChange(nextLanguage: string) {
        const params = new URLSearchParams(searchParams)
        setFailure(null)
        params.set('language', nextLanguage)
        setSearchParams(params)
    }

    if (!exercise) {
        return (
            <main className="workspace">
                <section className="panel unavailable-page">
                    <h1>{contentError || '학습 내용을 불러오는 중입니다.'}</h1>
                    <p>학습 목록에서 학습할 항목을 선택해 주세요.</p>
                    {contentError && <button className="secondary-button" onClick={retryContent}>다시 시도</button>}
                    <Link className="primary-button" to="/exercises">학습 목록으로</Link>
                </section>
            </main>
        )
    }

    const languageLabel = formatLanguageStandard(exercise.language, exercise.standard)
    const languageChanging = exercise.language !== language
    const presentation = getExercisePresentation(exercise)
    const categoryGroup = exerciseGroups.find(group => group.categories.includes(exercise.category))

    const categoryId = categoryGroup?.id ?? exercise.category
    const categoryLabel = categoryGroup?.label ?? presentation.label

    return (
        <main className="workspace">
            {groupError && <p role="alert">{groupError}</p>}
            {/* 과제 제목 */}
            <div className="breadcrumb">
                <Link to="/exercises">학습 목록</Link>
                <span>/</span>
                <Link to={`/exercises?category=${categoryId}#catalog-heading`}>{categoryLabel}</Link>
                <span>/</span>
                <strong>{exercise.title}</strong>
            </div>
            <section className="exercise-heading">
                <div>
                    <div className="exercise-title">
                        <h1>{exercise.title}</h1>
                        <LanguageSelect
                            label="구현 언어"
                            value={language}
                            options={exercise.languages}
                            onChange={handleLanguageChange}
                        />
                        {languageChanging && !contentError && <span className="language-status" role="status">불러오는 중…</span>}
                    </div>
                    {contentError && (
                        <div className="language-status" role="alert">
                            {contentError} 현재 {languageLabel} 코드를 표시하고 있습니다.
                            <button className="secondary-button" onClick={retryContent}>다시 시도</button>
                        </div>
                    )}
                    <p>{presentation.introduction}</p>
                </div>
                <Link className="primary-button" to={`/exercises/${exerciseId}/submissions`}>제출 기록</Link>
            </section>

            {/* 학습·실습 탭 */}
            <div
                className="tabs"
                role="tablist"
                aria-label="학습·실습 화면"
                onKeyDown={handleTabKeyDown}
            >
                <button
                    ref={learningTab}
                    id="learning-tab"
                    tabIndex={activeTab === 'learning' ? 0 : -1}
                    role="tab"
                    aria-selected={activeTab === 'learning'}
                    aria-controls="exercise-panel"
                    onClick={() => handleTabChange('learning')}
                >
                    학습하기
                </button>
                <button
                    ref={practiceTab}
                    id="training-tab"
                    tabIndex={activeTab === 'training' ? 0 : -1}
                    role="tab"
                    aria-selected={activeTab === 'training'}
                    aria-controls="exercise-panel"
                    onClick={() => handleTabChange('training')}
                >
                    실습하기
                </button>
                <span className="tab-note">
                    {presentation.note}
                </span>
            </div>

            {/* 탭 전환은 초안과 채점을 유지하고 언어·버전 전환은 새 상태로 시작 */}
            <ExerciseWorkspace
                key={`${exercise.id}:${exercise.version}:${exercise.language}`}
                exercise={exercise}
                memberId={member?.id}
                activeTab={activeTab}
                languageChanging={languageChanging}
                languageLabel={languageLabel}
                presentation={presentation}
                stepIndex={stepIndex}
                onStepChange={setStepIndex}
            />
        </main>
    )
}
