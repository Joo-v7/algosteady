import { lazy, Suspense } from 'react'
import type { ExerciseDetails } from '../../api/exercises'
import { languages } from '../../presentation/languagePresentation'
import ExecutionResultPanel from '../../components/ExecutionResultPanel'
import type { useCodeExecution } from './useCodeExecution'

// 실습 탭을 처음 열 때만 Monaco와 편집기 작업자를 내려받음
const CodeEditor = lazy(() => import('./CodeEditor'))

interface PracticePanelProps {
    exercise: ExerciseDetails
    languageChanging: boolean
    languageLabel: string
    categoryLabel: string
    code: string
    onCodeChange: (code: string) => void
    exampleIndex: number
    onExampleChange: (index: number) => void
    execution: ReturnType<typeof useCodeExecution>
}

export default function PracticePanel({
    exercise, languageChanging, languageLabel, categoryLabel, code, onCodeChange,
    exampleIndex, onExampleChange, execution
}: PracticePanelProps) {
    const { execute, result: job, kind: resultKind, busy: runBusy, error: executionError } = execution
    const disabled = runBusy || languageChanging
    const submissionFilename = languages[exercise.language].filename
    const publicExamples = exercise.publicExamples
    const example = publicExamples[exampleIndex]
    const executedExampleIndex = publicExamples.findIndex(item => item.id === job?.exampleId)
    const resultExampleNumber = job?.kind === 'RUN' && executedExampleIndex >= 0 ? executedExampleIndex + 1 : undefined

    return (
        <>
            {/* 실습 안내 */}
            <section className="panel training-intro">
                <h2>구현 과제</h2>
                <p>{exercise.contract.scope}</p>
            </section>

            {/* 입출력 예제 */}
            <section className="panel example-panel">
                <div className="panel-heading">
                    <h2>입출력 예제</h2>
                    <label className="sr-only" htmlFor="example-select">예제 선택</label>
                    <select id="example-select" disabled={languageChanging} value={exampleIndex} onChange={event => onExampleChange(Number(event.target.value))}>
                        {publicExamples.map((item, index) => (
                            <option key={item.id} value={index}>예제 {index + 1}</option>
                        ))}
                    </select>
                </div>
                <div className="example-columns">
                    <div>
                        <h3>예제 입력</h3>
                        <pre>{example.input}</pre>
                    </div>
                    <div>
                        <h3>예제 출력</h3>
                        <pre>{example.expected.stdout || '(출력 없음)'}</pre>
                    </div>
                </div>
            </section>

            {/* 코드 작성과 초안 저장 */}
            <section className="panel editor-panel">
                <div className="editor-heading">
                    <div className="editor-file">
                        <span><span className="file-dot" />{submissionFilename}</span>
                        <span>{languageLabel} · 시작 코드 제공</span>
                    </div>
                    <div className="execution-actions">
                        <button className="secondary-button" disabled={disabled} onClick={() => execute({ kind: 'RUN', exampleId: example.id }, code)}>
                            {runBusy && resultKind === 'RUN' ? '실행 중…' : '실행'}
                        </button>
                        <button className="primary-button" disabled={disabled} onClick={() => execute({ kind: 'GRADING' }, code)}>
                            {runBusy && resultKind === 'GRADING' ? '채점 중…' : '제출'}
                        </button>
                    </div>
                </div>
                <div className="code-editor">
                    <Suspense fallback={<p role="status">편집기를 불러오는 중입니다.</p>}>
                        <CodeEditor
                            language={exercise.language}
                            path={`${exercise.id}/${submissionFilename}`}
                            label={`${languageLabel} ${categoryLabel} 구현 코드`}
                            value={code}
                            readOnly={languageChanging}
                            onChange={onCodeChange}
                        />
                    </Suspense>
                </div>
            </section>

            {execution.submissionError && (
                <p role="alert">
                    {execution.submissionError}
                    {job && ' 아래는 이전 제출 결과입니다.'}
                </p>
            )}
            {(job || runBusy || executionError) && (
                <ExecutionResultPanel
                    variant="practice"
                    job={job}
                    kind={resultKind}
                    pending={runBusy}
                    error={executionError}
                    currentCode={code}
                    exampleNumber={resultExampleNumber}
                />
            )}
        </>
    )
}
