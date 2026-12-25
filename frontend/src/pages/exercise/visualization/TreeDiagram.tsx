import type { TreeStep } from '../../../api/exercises'

export default function TreeDiagram({ step, isHeap, nullLabel = 'NULL' }: {
    step: TreeStep
    isHeap: boolean
    nullLabel?: string
}) {
    // 배열 인덱스로 노드 깊이와 좌표 계산
    const treeNodes = step.tree.flatMap((value, index) => {
        if (value === null) {
            return []
        }
        const depth = Math.floor(Math.log2(index + 1))
        const x = (index - (2 ** depth - 1) + 0.5) * 640 / 2 ** depth
        const y = 40 + depth * 80
        return [{ value, index, depth, x, y }]
    })
    const treeHeight = treeNodes.length ? (Math.max(...treeNodes.map(node => node.depth)) + 1) * 80 + 70 : 0

    return (
        <div className="tree-diagram">
            {treeNodes.length ? (
                <svg viewBox={`0 0 640 ${treeHeight}`} role="img" aria-label={isHeap ? `힙, 루트는 ${step.tree?.[0]}, 노드 ${treeNodes.length}개` : `이진 트리, root는 ${step.tree?.[0]}, 노드 ${treeNodes.length}개`}>
                    {treeNodes.map(node => {
                        let nodeState: string | undefined
                        if (step.activeNode === node.index) {
                            nodeState = 'active'
                        } else if (step.visited?.includes(node.index)) {
                            nodeState = 'visited'
                        }

                        let nodeTitle: string
                        if (isHeap) {
                            nodeTitle = `heap[${node.index + 1}] = ${node.value}`
                        } else {
                            const leftValue = step.tree[node.index * 2 + 1] ?? nullLabel
                            const rightValue = step.tree[node.index * 2 + 2] ?? nullLabel
                            nodeTitle = `${node.value} 노드, left는 ${leftValue}, right는 ${rightValue}`
                        }
                        return (
                            <g className="tree-node" data-state={nodeState} key={node.index}>
                                <title>{nodeTitle}</title>
                                {[0, 1].map(side => {
                                    const childIndex = node.index * 2 + 1 + side
                                    const childDepth = node.depth + 1
                                    const childX = (childIndex - (2 ** childDepth - 1) + 0.5) * 640 / 2 ** childDepth
                                    const childY = node.y + 80
                                    const childValue = step.tree[childIndex]
                                    let edgeLabel: string | number
                                    if (isHeap) {
                                        edgeLabel = childIndex + 1
                                    } else {
                                        edgeLabel = side === 0 ? 'left' : 'right'
                                    }
                                    if (isHeap && childValue == null) {
                                        return null
                                    }
                                    return (
                                        <g className="tree-edge" key={side}>
                                            <line x1={node.x} y1={node.y + 19} x2={childX} y2={childY - 21} />
                                            <text x={(node.x + childX) / 2} y={node.y + 40}>{edgeLabel}</text>
                                            {childValue == null && <text className="tree-null" x={childX} y={childY + 4}>{nullLabel}</text>}
                                        </g>
                                    )
                                })}
                                <circle cx={node.x} cy={node.y} r="19" />
                                <text className="tree-value" x={node.x} y={node.y + 5}>{node.value}</text>
                                {step.visited?.includes(node.index) && <text className="tree-order" x={node.x + 27} y={node.y - 14}>{step.visited.indexOf(node.index) + 1}</text>}
                                {isHeap && <text className="heap-index" x={node.x} y={node.y - 26}>[{node.index + 1}]</text>}
                                {!isHeap && node.index === 0 && <text className="tree-root" x={node.x} y={node.y - 26}>root</text>}
                            </g>
                        )
                    })}
                </svg>
            ) : <span className="list-pointer">{isHeap ? '빈 힙 · heap_size = 0' : `root → ${nullLabel}`}</span>}
        </div>
    )
}
