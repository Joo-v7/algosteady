import { Link } from 'react-router'
import type { ExerciseSummary } from '../../api/exercises'
import { getLanguageName } from '../../presentation/languagePresentation'
import { getExercisePresentation } from '../../presentation/exercisePresentation'

// 오늘의 추천과 학습 목록에서 같은 콘텐츠 정보·이동 버튼 사용
export default function ExerciseCard({ exercise, featured = false, dailyCompleted = false, dailyAttempted = false }: {
    exercise: ExerciseSummary
    featured?: boolean
    dailyCompleted?: boolean
    dailyAttempted?: boolean
}) {
    const presentation = getExercisePresentation(exercise)
    const Heading = featured ? 'h2' : 'h3'
    return (
        <article className={`panel exercise-card${featured ? ' featured-exercise-card' : ''}`}>
            <div className="exercise-card-content">
                {featured && (dailyCompleted || dailyAttempted) && (
                    <span className="daily-completion" data-status={dailyCompleted ? 'completed' : 'in-progress'}>
                        {dailyCompleted ? '완료' : '진행 중'}
                    </span>
                )}
                <div className="section-label">{presentation.family === 'ALGORITHMS' ? '알고리즘' : '자료구조'} · {presentation.label}</div>
                <Heading>{exercise.title}</Heading>
                <p className="exercise-card-description">{exercise.description}</p>
                <div className="concept-tags">
                    <span>{exercise.languages.map(getLanguageName).join(' · ')}</span>
                    <span>{presentation.listTag}</span>
                </div>
            </div>
            <div className="exercise-card-actions">
                <Link className="secondary-button" to={`/exercises/${exercise.id}`}>학습하기</Link>
                <Link className="primary-button" to={`/exercises/${exercise.id}?tab=training`}>실습하기</Link>
            </div>
        </article>
    )
}
