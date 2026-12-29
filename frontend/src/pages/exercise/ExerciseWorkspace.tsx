import { useEffect, useRef, useState } from 'react'
import { getReference } from '../../api/exercises'
import type { ExerciseDetails } from '../../api/exercises'
import type { ExercisePresentation } from '../../presentation/exercisePresentation'
import CriteriaPanel from './CriteriaPanel'
import LearningPanel from './LearningPanel'
import PracticePanel from './PracticePanel'
import { useCodeDraft } from './useCodeDraft'
import { useCodeExecution } from './useCodeExecution'

interface ExerciseWorkspaceProps {
    exercise: ExerciseDetails
    memberId?: string
    activeTab: 'learning' | 'training'
    languageChanging: boolean
    languageLabel: string
    presentation: ExercisePresentation
    stepIndex: number
    onStepChange: (index: number) => void
}

export default function ExerciseWorkspace({
    exercise, memberId, activeTab, languageChanging, languageLabel, presentation, stepIndex, onStepChange
}: ExerciseWorkspaceProps) {
    const draft = useCodeDraft(exercise)
    const execution = useCodeExecution(exercise, memberId, languageChanging)
    const [exampleIndex, setExampleIndex] = useState(0)
    const [referenceOpen, setReferenceOpen] = useState(false)
    const [referenceCode, setReferenceCode] = useState('')
    const [referenceLoading, setReferenceLoading] = useState(false)
    const [referenceError, setReferenceError] = useState('')
    const referenceRequest = useRef<AbortController | null>(null)

    useEffect(() => {
        return () => referenceRequest.current?.abort()
    }, [])

    // 기준 코드 조회 및 표시
    async function handleReferenceToggle() {
        if (languageChanging) {
            return
        }
        if (referenceOpen) {
            setReferenceOpen(false)
            return
        }
        const controller = new AbortController()
        referenceRequest.current = controller
        const { signal } = controller
        setReferenceLoading(true)
        setReferenceError('')
        try {
            const reference = await getReference(exercise.id, exercise.version, signal, exercise.language)
            if (signal.aborted) {
                return
            }
            setReferenceCode(reference.code)
            setReferenceOpen(true)
        } catch (error) {
            if (!signal.aborted) {
                setReferenceError(error instanceof Error ? error.message : '기준 코드를 조회하지 못했습니다.')
            }
        } finally {
            if (!signal.aborted) {
                setReferenceLoading(false)
            }
        }
    }

    return (
        <>
            {draft.error && <p role="alert">{draft.error}</p>}
            {activeTab === 'learning' && execution.submissionError && <p role="alert">{execution.submissionError}</p>}
            {execution.storageError && <p role="alert">{execution.storageError}</p>}
            {activeTab === 'learning' && execution.error && <p role="alert">{execution.error}</p>}
            <div id="exercise-panel" role="tabpanel" aria-labelledby={`${activeTab}-tab`} className="content-grid" data-tab={activeTab}>
                {activeTab === 'learning' ? (
                    <div className="main-column">
                        <LearningPanel
                            exercise={exercise}
                            presentation={presentation}
                            stepIndex={stepIndex}
                            onStepChange={onStepChange}
                        />
                        <section className="panel reference-panel">
                            <div className="panel-heading">
                                <div>
                                    <h2>기준 코드</h2>
                                    <p>먼저 직접 작성한 뒤 비교해 보세요.</p>
                                </div>
                                <button
                                    className="secondary-button"
                                    aria-expanded={referenceOpen}
                                    aria-controls="reference-code"
                                    onClick={handleReferenceToggle}
                                    disabled={referenceLoading || languageChanging}
                                >
                                    {referenceOpen ? '코드 접기' : '기준 코드 보기'}
                                </button>
                            </div>
                            {referenceError && <p role="alert">{referenceError}</p>}
                            {referenceOpen && (
                                <pre id="reference-code">{referenceCode}</pre>
                            )}
                        </section>
                    </div>
                ) : (
                    <>
                        <div className="main-column">
                            <PracticePanel
                                exercise={exercise}
                                languageChanging={languageChanging}
                                languageLabel={languageLabel}
                                categoryLabel={presentation.label}
                                code={draft.code}
                                onCodeChange={draft.updateCode}
                                exampleIndex={exampleIndex}
                                onExampleChange={setExampleIndex}
                                execution={execution}
                            />
                        </div>
                        <CriteriaPanel
                            exercise={exercise}
                            code={draft.code}
                            gradingJob={execution.gradingJob}
                            gradingError={execution.gradingError}
                        />
                    </>
                )}
            </div>
        </>
    )
}
