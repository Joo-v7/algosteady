import type { ExerciseDetails } from '../../api/exercises'
import type { ExercisePresentation } from '../../presentation/exercisePresentation'
import LearningVisualization from './visualization/LearningVisualization'

interface LearningPanelProps {
    exercise: ExerciseDetails
    presentation: ExercisePresentation
    stepIndex: number
    onStepChange: (index: number) => void
}

export default function LearningPanel({ exercise, presentation, stepIndex, onStepChange }: LearningPanelProps) {
    return (
        <>
            {/* 핵심 개념 */}
            <section className="panel concept-panel">
                <h2>{exercise.learning.concept.title}</h2>
                {exercise.learning.concept.paragraphs.map(paragraph => (
                    <p key={paragraph}>{paragraph}</p>
                ))}
                <div className="concept-tags">
                    <span>{presentation.tag}</span>
                    <span>{presentation.detail}</span>
                </div>
            </section>

            {/* 연산별 상태 변화 */}
            <section className="panel simulation-panel">
                <div className="panel-heading">
                    <h2>{presentation.simulationTitle}</h2>
                    <span className="step-counter">{stepIndex + 1} / {exercise.learning.steps.length}</span>
                </div>
                <LearningVisualization exercise={exercise} stepIndex={stepIndex} />
                <div className="step-controls">
                    <button className="text-button" disabled={stepIndex === 0} onClick={() => onStepChange(stepIndex - 1)}>
                        ← 이전
                    </button>
                    <div className="step-dots">
                        {exercise.learning.steps.map((item, index) => (
                            <button
                                key={`${item.operation}-${index}`}
                                aria-label={`${index + 1}단계: ${item.operation}`}
                                aria-current={stepIndex === index ? 'step' : undefined}
                                onClick={() => onStepChange(index)}
                            />
                        ))}
                    </div>
                    <button className="text-button" disabled={stepIndex === exercise.learning.steps.length - 1} onClick={() => onStepChange(stepIndex + 1)}>
                        다음 →
                    </button>
                </div>
            </section>

            {/* 함수별 구현 규격 */}
            <section className="panel">
                <div className="section-label">구현할 연산</div>
                <h2>{exercise.contract.functions.length}개의 함수로 완성하기</h2>
                <div className="function-list">
                    {exercise.contract.functions.map(item => (
                        <details key={item.name}>
                            <summary>
                                <code>{item.signature}</code>
                                <span>+</span>
                            </summary>
                            <p>{item.behavior}</p>
                        </details>
                    ))}
                </div>
            </section>
        </>
    )
}
