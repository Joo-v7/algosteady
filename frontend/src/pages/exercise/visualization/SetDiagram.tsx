import type { SetStep } from '../../../api/exercises'

export default function SetDiagram({ step }: { step: SetStep }) {
    const setParents = step.parents
    // 부모 배열을 따라 대표 원소와 깊이 확인
    const setRoots = setParents.flatMap((parent, index) => parent === -1 ? [index] : [])
    const setNodes = setParents.map((parent, index) => {
        let root = index
        let depth = 0
        while (setParents[root] !== -1) {
            root = setParents[root]
            depth++
        }
        return {
            index,
            parent,
            root,
            depth
        }
    })
    // 같은 집합·깊이의 노드를 나란히 배치
    const setLayout = setNodes.map(node => {
        const peers = setNodes.filter(other => other.root === node.root && other.depth === node.depth)
        const group = setRoots.indexOf(node.root)
        const x = (group + (peers.indexOf(node) + 0.5) / peers.length) * 640 / setRoots.length
        const y = 40 + node.depth * 80
        return { ...node, x, y }
    })
    const setHeight = setNodes.length ? (Math.max(...setNodes.map(node => node.depth)) + 1) * 80 + 30 : 0

    return (
        <>
            <div className="tree-diagram set-diagram">
                {setNodes.length ? (
                    <svg viewBox={`0 0 640 ${setHeight}`} role="img" aria-label={`서로소 집합 ${setRoots.length}개, 화살표는 원소에서 부모 방향`}>
                        <defs>
                            <marker id="set-parent-arrow" markerWidth="6" markerHeight="6" refX="6" refY="3" orient="auto">
                                <path d="M 0 0 L 6 3 L 0 6 Z" />
                            </marker>
                        </defs>
                        {setLayout.filter(node => node.parent !== -1).map(node => {
                            const parent = setLayout[node.parent]
                            return <line key={node.index} x1={node.x} y1={node.y - 19} x2={parent.x} y2={parent.y + 19} markerEnd="url(#set-parent-arrow)" />
                        })}
                        {setLayout.map(node => {
                            let nodeState: string | undefined
                            if (step.activeNode === node.index) {
                                nodeState = 'active'
                            } else if (step.visited?.includes(node.index)) {
                                nodeState = 'visited'
                            }
                            return (
                                <g className="tree-node set-node" data-state={nodeState} key={node.index}>
                                    <title>{`원소 ${node.index}, parent는 ${node.parent}, 대표는 ${node.root}`}</title>
                                    <circle cx={node.x} cy={node.y} r="19" />
                                    <text className="tree-value" x={node.x} y={node.y + 5}>{node.index}</text>
                                    {node.parent === -1 && <text x={node.x} y={node.y - 26}>대표</text>}
                                </g>
                            )
                        })}
                    </svg>
                ) : <span className="list-pointer">원소가 없습니다.</span>}
            </div>
            <div className="parent-array" aria-label="부모 배열, -1은 대표 원소">
                {setParents.map((parent, index) => (
                    <span className="parent-slot" data-active={step.activeNode === index} key={index}>
                        <small>[{index}]</small>
                        <strong>{parent}</strong>
                    </span>
                ))}
            </div>
            <p className="set-legend">화살표는 원소 → 부모 방향입니다. -1은 대표, 초록색은 찾은 경로입니다.</p>
        </>
    )
}
