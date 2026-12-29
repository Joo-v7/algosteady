import type { Job } from '../../api/runs'

type SubmissionTest = Job['tests'][number]

export default function SubmissionTestResult({ test }: { test: SubmissionTest }) {
    const { actual, expected } = test
    const skipped = actual.status === 'NOT_EXECUTED'
    let label = test.passed ? '통과' : '실패'
    if (skipped) {
        label = '미실행'
    }

    const seconds = actual.executionTimeNanos == null ? null : actual.executionTimeNanos / 1000000000
    let error = actual.stderr || actual.message
    if (!error && !test.passed && actual.exitCode !== expected.exitCode) {
        error = '프로그램이 예상과 다르게 종료되었습니다.'
    }

    return (
        <details className="history-test">
            <summary>
                <span>{test.description}</span>
                <span className="result-status" data-status={test.passed ? 'passed' : 'failed'}>{label}</span>
                <span className="result-time">{seconds == null ? '—' : seconds.toFixed(3)} s</span>
            </summary>
            {skipped ? (
                <p className="history-test-note">이 테스트는 실행되지 않았습니다.</p>
            ) : (
                <div className="test-comparison">
                    <div className="test-input">
                        <h3>입력</h3>
                        <pre>{test.input || '(입력 없음)'}</pre>
                    </div>
                    <div>
                        <h3>기대 출력</h3>
                        <pre>{expected.stdout || '(출력 없음)'}</pre>
                    </div>
                    <div>
                        <h3>실제 출력</h3>
                        <pre>{actual.stdout || '(출력 없음)'}</pre>
                    </div>
                    {error && (
                        <div className="test-error">
                            <h3>오류</h3>
                            <pre>{error}</pre>
                        </div>
                    )}
                </div>
            )}
        </details>
    )
}
