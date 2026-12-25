import type { SearchStep } from '../../../api/exercises'

export default function SearchDiagram({ step }: { step: SearchStep }) {
    const stepValues = step.values
    return (
        <div className="search-array" aria-label={`정렬된 배열, 찾는 키 ${step.target}, 범위 ${step.low}~${step.high}`}>
            {stepValues.map((value, index) => (
                <div className="search-slot" data-in-range={index >= step.low && index <= step.high} data-middle={step.activeNode === index} data-found={step.result === index} key={index}>
                    <small>[{index}]</small>
                    <strong>{value}</strong>
                    <span>{[step.low === index ? 'low' : '', step.activeNode === index ? 'mid' : '', step.high === index ? 'high' : ''].filter(Boolean).join(' · ') || ' '}</span>
                </div>
            ))}
        </div>
    )
}
