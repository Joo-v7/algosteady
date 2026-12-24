import type { ReactNode } from 'react'
import type { ExerciseDetails } from '../../api/exercises'
import type { Job } from '../../api/runs'
import { criterionLabels } from '../../presentation/jobPresentation'

interface CriteriaPanelProps {
    exercise: ExerciseDetails
    code: string
    gradingJob: Job | null
    gradingError: string
}

export default function CriteriaPanel({ exercise, code, gradingJob, gradingError }: CriteriaPanelProps) {
    const linked = exercise.contract.storage === 'linked'

    // 등록된 실습 안내 우선 표시, 안내가 없는 스택·선형 큐만 기본 문구 적용
    let practiceNotes: ReactNode
    if (exercise.learning.notes?.length) {
        practiceNotes = exercise.learning.notes.map((note, index) => (
            <div key={note.title}>
                {index > 0 && <div className="contract-divider" />}
                <h3>{note.title}</h3>
                <p>{note.description}</p>
            </div>
        ))
    } else {
        switch (exercise.category) {
            case 'queue':
                if (!linked && !exercise.contract.circular) {
                    practiceNotes = (
                        <>
                            <h3>front는 다음 값의 바로 앞</h3>
                            <p>초기 front와 rear는 -1입니다. front와 rear가 같으면 비어 있고, 저장된 값의 개수는 <code>rear - front</code>입니다.</p>
                            <div className="contract-divider" />
                            <h3>앞 공간은 재사용하지 않습니다</h3>
                            <p>rear가 마지막 칸에 도달하면 포화 상태입니다. 포화 상태의 enqueue와 빈 상태의 dequeue는 오류 출력 후 종료합니다.</p>
                        </>
                    )
                }
                break
            case 'stack':
                if (!linked) {
                    practiceNotes = (
                        <>
                            <h3>빈 스택의 top은 -1</h3>
                            <p>
                                값 하나가 있으면 0, 가득 차면 {exercise.contract.initialCapacity !== undefined ? 'capacity - 1' : (exercise.contract.capacity ?? 0) - 1}입니다.
                                {' '}저장된 값의 개수는 <code>top + 1</code>입니다.
                            </p>
                            <div className="contract-divider" />
                            <h3>오류도 구현의 일부</h3>
                            <p>
                                {exercise.contract.growthFactor !== undefined
                                    ? `포화 상태의 push는 용량을 ${exercise.contract.growthFactor}배로 늘립니다. 메모리 할당 실패와 빈 상태의 pop·peek는 오류 출력 후 종료합니다.`
                                    : '스택이 가득 차면 push는 오류를 출력하고 기존 값을 유지합니다. 빈 스택에서 pop이나 peek를 호출하면 오류를 출력하고 종료합니다.'}
                            </p>
                        </>
                    )
                }
                break
        }
    }

    return (
        <aside className="side-column">
            {/* 채점 기준 */}
            <section className="panel criteria-panel">
                <h2>채점 기준 <span>{exercise.criteria.length}</span></h2>
                {gradingError && <p role="alert">{gradingError}</p>}
                <ol className="criteria-list">
                    {exercise.criteria.map(criterion => {
                        const result = gradingJob?.criteria.find(item => item.criterionId === criterion.id)
                        const status = result?.status ?? 'PENDING'
                        return (
                            <li key={criterion.id} data-status={status}>
                                <span className="criterion-circle" />
                                <div>
                                    <strong>{criterion.title}</strong>
                                    <p>{criterion.description}</p>
                                    {result && <p>{result.passedTests} / {result.totalTests} 테스트 통과</p>}
                                </div>
                                <span className="waiting-label">{criterionLabels[status]}</span>
                            </li>
                        )
                    })}
                </ol>
                <div className="criteria-note">
                    {gradingJob && <p>최근 제출 결과</p>}
                    {gradingJob ? `통과 ${gradingJob.criteria.filter(item => item.status === 'PASSED').length} / ${gradingJob.criteria.length}` : '아직 제출하지 않았습니다.'}
                    {gradingJob && gradingJob.code !== code && <p>수정 전 코드의 결과</p>}
                </div>
            </section>

            {/* 구현 시 주의사항 */}
            {practiceNotes && (
                <section className="contract-note">
                    <span className="section-label">구현 시 주의사항</span>
                    {practiceNotes}
                </section>
            )}
        </aside>
    )
}
