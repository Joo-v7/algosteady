import type { Job } from '../../api/runs'
import { criterionLabels } from '../../presentation/jobPresentation'
import SubmissionTestResult from './SubmissionTestResult'

export default function SubmissionCriteria({ job }: { job: Job }) {
    return (
        <section className="panel history-panel">
            <h2>기준별 상세</h2>
            <ol className="criteria-list history-criteria">
                {job.criteria.map(criterion => {
                    const criterionTests = job.tests.filter(test => test.criterionId === criterion.criterionId)
                    return (
                        <li key={criterion.criterionId} data-status={criterion.status}>
                            <details className="criterion-detail">
                                <summary>
                                    <span className="criterion-circle" />
                                    <strong>{criterion.title}</strong>
                                    <span className="waiting-label">{criterionLabels[criterion.status]}</span>
                                    <span className="criterion-count">{criterion.passedTests} / {criterion.totalTests} 테스트 통과</span>
                                </summary>
                                <p className="criterion-description">{criterion.description}</p>
                                {criterionTests.length === 0 && (
                                    <p className="history-test-note">{criterion.status === 'UNAVAILABLE' ? '검사를 완료하지 못했습니다.' : '아직 실행 결과가 없습니다.'}</p>
                                )}
                                {criterionTests.map(test => (
                                    <SubmissionTestResult key={test.testId} test={test} />
                                ))}
                            </details>
                        </li>
                    )
                })}
            </ol>
        </section>
    )
}
