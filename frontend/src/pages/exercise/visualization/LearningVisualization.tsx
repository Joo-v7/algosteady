import type { ReactNode } from 'react'
import type { ExerciseDetails } from '../../../api/exercises'
import ArraySequenceDiagram from './ArraySequenceDiagram'
import LinkedSequenceDiagram from './LinkedSequenceDiagram'
import SortDiagram from './SortDiagram'
import GraphDiagram from './GraphDiagram'
import StringDiagram from './StringDiagram'
import TrieDiagram from './TrieDiagram'
import ExhaustiveDiagram from './ExhaustiveDiagram'
import NQueenDiagram from './NQueenDiagram'
import ActivityDiagram from './ActivityDiagram'
import FibonacciDiagram from './FibonacciDiagram'
import KnapsackDiagram from './KnapsackDiagram'
import LcsDiagram from './LcsDiagram'
import TwoPointerDiagram from './TwoPointerDiagram'
import SlidingWindowDiagram from './SlidingWindowDiagram'
import SearchDiagram from './SearchDiagram'
import SetDiagram from './SetDiagram'
import HashDiagram from './HashDiagram'
import TreeDiagram from './TreeDiagram'

// 과제별 학습 상태 시각화
export default function LearningVisualization({ exercise, stepIndex }: {
    exercise: ExerciseDetails
    stepIndex: number
}) {
    let diagram: ReactNode
    let details: ReactNode
    let trace: string[] | undefined
    let traceLabel = '누적 출력'
    const nullLabel = exercise.language === 'python' ? 'None' : 'NULL'
    const step = exercise.learning.steps[stepIndex]

    // 과제 분류에 맞는 그림·현재 값·실행 과정 선택
    switch (exercise.category) {
        case 'dp': {
            const step = exercise.learning.steps[stepIndex]
            switch (step.problem) {
                case 'lcs':
                    diagram = <LcsDiagram step={step} />
                    details = (
                        <>
                            <span>a 길이 <strong>{step.a.length}</strong></span>
                            <span>b 길이 <strong>{step.b.length}</strong></span>
                        </>
                    )
                    break
                case 'knapsack':
                    diagram = <KnapsackDiagram step={step} />
                    details = (
                        <>
                            <span>물건 수 <strong>{step.items.length}</strong></span>
                            <span>배낭 용량 <strong>{step.capacity}</strong></span>
                        </>
                    )
                    break
                default:
                    diagram = <FibonacciDiagram step={step} />
                    details = (
                        <>
                            <span>목표 n <strong>{step.target}</strong></span>
                            <span>현재 항 <strong>{step.activeIndex ?? '—'}</strong></span>
                        </>
                    )
            }
            trace = step.trace
            traceLabel = '동적 계획법 계산 과정'
            break
        }
        case 'greedy': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <ActivityDiagram step={step} />
            details = (
                <>
                    <span>검사 <strong>{step.processed} / {step.activities.length}</strong></span>
                    <span>선택 <strong>{step.selected.length}</strong></span>
                    <span>마지막 종료 <strong>{step.lastEnd ?? '—'}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '그리디 선택 과정'
            break
        }
        case 'backtracking': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <NQueenDiagram step={step} />
            details = (
                <>
                    <span>다음 행 <strong>{step.row === step.size ? '완성' : step.row}</strong></span>
                    <span>찾은 해 <strong>{step.solutions}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '백트래킹 과정'
            break
        }
        case 'exhaustive': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <ExhaustiveDiagram step={step} />
            details = (
                <>
                    <span>탐색 깊이 <strong>{step.depth}</strong></span>
                    <span>선택 개수 <strong>{step.selected.length}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '완전 탐색 과정'
            break
        }
        case 'string': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <StringDiagram step={step} />
            details = <span>본문 길이 <strong>{step.text.length}</strong></span>
            trace = step.trace
            traceLabel = '문자열 처리 과정'
            break
        }
        case 'trie': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <TrieDiagram step={step} />
            details = (
                <>
                    <span>노드 <strong>{step.nodes.length}</strong></span>
                    <span>단어 <strong>{step.nodes.filter(node => node.terminal).length}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '트라이 연산 과정'
            break
        }
        case 'graph': {
            const step = exercise.learning.steps[stepIndex]
            const directed = Boolean(exercise.contract.directed)
            const edgeCount = step.adjacency.reduce((count, neighbors) => count + neighbors.length, 0) / (directed ? 1 : 2)
            const representation = exercise.contract.representation ?? (exercise.contract.storage === 'linked' ? 'list' : 'matrix')
            diagram = <GraphDiagram step={step} representation={representation} directed={directed} nullLabel={nullLabel} />
            details = (
                <>
                    <span>정점 <strong>{step.adjacency.length}</strong></span>
                    <span>간선 <strong>{edgeCount}</strong></span>
                    {step.totalWeight != null && <span>선택 비용 <strong>{step.totalWeight}</strong></span>}
                    {step.source != null && <span>시작점 <strong>{step.source}</strong></span>}
                    {step.intermediate != null && <span>경유 정점 <strong>{step.intermediate}</strong></span>}
                </>
            )
            trace = step.trace
            traceLabel = '그래프 연산 과정'
            break
        }
        case 'sort': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <SortDiagram step={step} />
            details = <span>원소 수 <strong>{step.values.length}</strong></span>
            trace = step.trace
            traceLabel = '정렬 과정'
            break
        }
        case 'sliding-window': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <SlidingWindowDiagram step={step} />
            details = (
                <>
                    <span>구간 길이 K <strong>{step.k}</strong></span>
                    <span>현재 범위 <strong>{step.start}~{step.end}</strong></span>
                    <span>현재 합 <strong>{step.sum}</strong></span>
                    <span>최대 합 <strong>{step.best ?? '—'}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '슬라이딩 윈도 계산 과정'
            break
        }
        case 'two-pointer': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <TwoPointerDiagram step={step} />
            details = (
                <>
                    <span>목표 합 <strong>{step.target}</strong></span>
                    <span>현재 합 <strong>{step.sum ?? '—'}</strong></span>
                    <span>left <strong>{step.left}</strong></span>
                    <span>right <strong>{step.right}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '투 포인터 탐색 과정'
            break
        }
        case 'search': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <SearchDiagram step={step} />
            details = (
                <>
                    <span>key <strong>{step.target}</strong></span>
                    <span>low <strong>{step.low}</strong></span>
                    <span>middle <strong>{step.activeNode ?? '—'}</strong></span>
                    <span>high <strong>{step.high}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '탐색 과정'
            break
        }
        case 'set': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <SetDiagram step={step} />
            details = (
                <>
                    <span>원소 수 <strong>{step.parents.length}</strong></span>
                    <span>집합 수 <strong>{step.parents.filter(parent => parent === -1).length}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '집합 연산 과정'
            break
        }
        case 'hash': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <HashDiagram step={step} nullLabel={nullLabel} />
            details = (
                <>
                    <span>버킷 <strong>{step.activeBucket ?? '—'}</strong></span>
                    <span>노드 수 <strong>{step.buckets.reduce((count, keys) => count + keys.length, 0)}</strong></span>
                </>
            )
            trace = step.trace
            traceLabel = '해싱 연산 과정'
            break
        }
        case 'heap': {
            const step = exercise.learning.steps[stepIndex]
            diagram = (
                <>
                    <TreeDiagram step={step} isHeap={true} />
                    <div className="heap-array" aria-label="힙 배열, 0번 칸 미사용">
                        <span className="heap-slot" data-unused="true"><small>[0]</small><strong>미사용</strong></span>
                        {step.values.map((value, index) => (
                            <span className="heap-slot" data-active={step.activeNode === index} key={index}>
                                <small>[{index + 1}]</small>
                                <strong>{value}</strong>
                            </span>
                        ))}
                    </div>
                </>
            )
            details = <span>heap_size <strong>{step.values.length}</strong></span>
            trace = step.trace
            traceLabel = '힙 연산 과정'
            break
        }
        case 'tree': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <TreeDiagram step={step} isHeap={false} nullLabel={nullLabel} />
            details = <span>root <strong>{step.tree[0] == null ? nullLabel : `${step.tree[0]} 노드`}</strong></span>
            trace = step.trace
            break
        }
        case 'recursion': {
            const step = exercise.learning.steps[stepIndex]
            diagram = <pre className="recursion-trace">{step.trace.join('\n')}</pre>
            break
        }
        default: {
            const step = exercise.learning.steps[stepIndex]
            const linked = exercise.contract.storage === 'linked'
            let frontLabel: string | number | undefined = step.front
            let rearLabel: string | number | undefined = step.rear
            let topLabel: string | number | undefined = step.top
            if (linked) {
                const firstNode = step.values.length ? `${step.values[0]} 노드` : nullLabel
                const lastNode = step.values.length ? `${step.values[step.values.length - 1]} 노드` : nullLabel
                frontLabel = firstNode
                rearLabel = lastNode
                topLabel = firstNode
            }
            if (exercise.category === 'linked-list' || linked) {
                diagram = <LinkedSequenceDiagram exercise={exercise} step={step} />
            } else {
                diagram = <ArraySequenceDiagram exercise={exercise} step={step} />
            }
            if (exercise.category === 'queue' || exercise.category === 'deque') {
                details = (
                    <>
                        <span>front <strong>{frontLabel}</strong></span>
                        <span>rear <strong>{rearLabel}</strong></span>
                    </>
                )
            } else if (exercise.category === 'stack') {
                details = <span>top <strong>{topLabel}</strong></span>
            }
        }
    }

    // 공통 시각화 설명을 선택한 언어의 변수 표기로 표시
    let traceText = trace?.join('\n').replaceAll('NULL', nullLabel)
    let stepDescription = (step.description ?? exercise.learning.operations.find(operation => operation.function === step.operation)?.description)?.replaceAll('NULL', nullLabel)
    if (exercise.language === 'python' && (exercise.category === 'sort' || exercise.category === 'search')) {
        traceText = traceText?.replace(/\blist\b/g, 'values').replace(/\bsorted\b/g, 'buffer')
        stepDescription = stepDescription?.replace(/\blist\b/g, 'values').replace(/\bsorted\b/g, 'buffer')
    }
    if (exercise.language === 'python' && exercise.category === 'graph') {
        traceText = traceText?.replaceAll('g->', 'g.').replace(/\benqueue\(/g, 'queue.append(').replaceAll('dequeue()', 'queue.popleft()')
        stepDescription = stepDescription?.replaceAll('g->', 'g.')
    }
    if (exercise.language === 'python' && exercise.category === 'two-pointer') {
        traceText = traceText?.replaceAll('{', '(').replaceAll('}', ')')
        stepDescription = stepDescription?.replaceAll('{', '(').replaceAll('}', ')')
    }
    let resultLabel: string | number
    if (typeof step.result !== 'string') {
        resultLabel = step.result ?? '—'
    } else if (exercise.language === 'python' && exercise.category === 'two-pointer') {
        resultLabel = step.result.replaceAll('{', '(').replaceAll('}', ')')
    } else {
        resultLabel = step.result.replaceAll('NULL', nullLabel)
    }
    const linked = exercise.category === 'linked-list' || (['queue', 'deque', 'stack'].includes(exercise.category) && exercise.contract.storage === 'linked')
    return (
        <div className="simulation" data-category={linked ? 'linked-list' : exercise.category} data-circular={exercise.category === 'linked-list' && Boolean(exercise.contract.circular)} data-doubly={linked && Boolean(exercise.contract.doubly)}>
            {diagram}
            {trace && <pre className="tree-output" aria-label={traceLabel}>{traceText}</pre>}
            <div className="operation-info">
                <span className="operation-caption">현재 연산</span>
                <code>{exercise.category === 'tree' && step.operation === 'root' ? `root = ${nullLabel}` : `${step.operation}(${String(step.argument ?? '').replaceAll('NULL', nullLabel)})`}</code>
                <div className="operation-values">
                    {details}
                    <span>반환값 <strong>{resultLabel}</strong></span>
                </div>
                <p>{stepDescription}</p>
            </div>
        </div>
    )
}
