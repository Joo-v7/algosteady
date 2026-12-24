import type { HashStep } from '../../../api/exercises'

export default function HashDiagram({ step, nullLabel }: {
    step: HashStep
    nullLabel: string
}) {
    return (
        <div className="hash-table" aria-label="버킷별 연결 리스트">
            {step.buckets.map((keys, bucket) => (
                <div className="hash-bucket" data-active={step.activeBucket === bucket} key={bucket}>
                    <strong className="hash-bucket-index">[{bucket}]</strong>
                    <div className="hash-chain" aria-label={`${bucket}번 버킷: ${keys.length ? keys.join(' → ') + ' → ' : ''}${nullLabel}`}>
                        <span className="list-pointer">→</span>
                        {keys.map(key => (
                            <div className="linked-node-group" key={key}>
                                <div className="linked-node">
                                    <strong>{key}</strong><span>link</span>
                                </div>
                                <span className="list-pointer">→</span>
                            </div>
                        ))}
                        <span className="list-pointer">{nullLabel}</span>
                    </div>
                </div>
            ))}
        </div>
    )
}
