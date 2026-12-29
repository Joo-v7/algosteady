import { Link } from 'react-router'
import type { SubmissionPage } from '../api/submissions'
import { formatSubmissionTime, getSubmissionVerdict } from '../presentation/jobPresentation'
import { getLanguageName } from '../presentation/languagePresentation'
import Pagination from './Pagination'

interface SubmissionHistoryProps {
    submissions: SubmissionPage | null
    error: string
    onRetry: () => void
    onPageChange: (page: number) => void
    showExercise?: boolean
    detailSearch?: string
}

export default function SubmissionHistory({
    submissions, error, onRetry, onPageChange, showExercise = false, detailSearch = ''
}: SubmissionHistoryProps) {
    if (error) {
        return (
            <div className="submission-error" role="alert">
                {error}
                <button className="secondary-button" onClick={onRetry}>다시 시도</button>
            </div>
        )
    }
    if (!submissions) {
        return <p role="status">제출 기록을 불러오는 중입니다.</p>
    }
    if (submissions.content.length === 0) {
        return <p>제출 기록이 없습니다.</p>
    }

    return (
        <>
            <div className="history-table-scroll">
                <table className="history-table">
                    <thead>
                        <tr>
                            {showExercise && <th>문제</th>}
                            <th>제출 시각</th>
                            <th>언어</th>
                            <th>결과</th>
                            <th>통과 기준</th>
                            <th>상세</th>
                        </tr>
                    </thead>
                    <tbody>
                        {submissions.content.map(submission => {
                            const job = submission.job
                            const { label, correct } = getSubmissionVerdict(submission)
                            return (
                                <tr key={submission.submissionId}>
                                    {showExercise && <td className="history-title">{job.exerciseTitle}</td>}
                                    <td>
                                        <time dateTime={submission.submittedAt}>{formatSubmissionTime(submission.submittedAt)}</time>
                                    </td>
                                    <td>{getLanguageName(submission.language)}</td>
                                    <td className="history-verdict" data-correct={correct}>{label}</td>
                                    <td>{job.passedCriteria} / {job.totalCriteria}</td>
                                    <td>
                                        <Link to={{ pathname: `/submissions/${submission.submissionId}`, search: detailSearch }}>
                                            상세<span className="detail-label"> 보기</span>
                                        </Link>
                                    </td>
                                </tr>
                            )
                        })}
                    </tbody>
                </table>
            </div>
            <Pagination
                label="제출 기록 페이지"
                page={submissions.page + 1}
                totalPages={submissions.totalPages}
                onPageChange={number => onPageChange(number - 1)}
            />
        </>
    )
}
