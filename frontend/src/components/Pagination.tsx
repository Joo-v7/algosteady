import { getPageNumbers } from './getPageNumbers'

interface PaginationProps {
    label: string
    page: number
    totalPages: number
    onPageChange: (page: number) => void
}

// 화면에 표시하는 페이지 번호는 항상 1부터 시작
export default function Pagination({ label, page, totalPages, onPageChange }: PaginationProps) {
    if (totalPages <= 1) {
        return null
    }

    const numbers = getPageNumbers(page, totalPages, 5)
    const mobileNumbers = getPageNumbers(page, totalPages, 3)

    return (
        <nav className="pagination" aria-label={label}>
            <button aria-label="처음 페이지" disabled={page === 1} onClick={() => onPageChange(1)}>«</button>
            <button aria-label="이전 페이지" disabled={page === 1} onClick={() => onPageChange(page - 1)}>‹</button>
            {numbers.map(number => (
                <button
                    key={number}
                    className={mobileNumbers.includes(number) ? undefined : 'desktop-only'}
                    aria-label={`${number}페이지`}
                    aria-current={number === page ? 'page' : undefined}
                    onClick={() => onPageChange(number)}
                >
                    {number}
                </button>
            ))}
            <button aria-label="다음 페이지" disabled={page === totalPages} onClick={() => onPageChange(page + 1)}>›</button>
            <button aria-label="마지막 페이지" disabled={page === totalPages} onClick={() => onPageChange(totalPages)}>»</button>
        </nav>
    )
}
