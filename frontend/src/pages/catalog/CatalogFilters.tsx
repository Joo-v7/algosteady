import { useRef, useState } from 'react'
import type { ExerciseGroup } from '../../api/exercises'

interface CatalogFiltersProps {
    categoryId: string
    keyword: string
    exerciseGroups: ExerciseGroup[]
    onSearch: (category: string, keyword: string) => void
}

// 검색 전 입력값만 폼에 두고, 확정된 검색 조건은 URL에서 복원
export default function CatalogFilters({ categoryId, keyword, exerciseGroups, onSearch }: CatalogFiltersProps) {
    const [categoryInput, setCategoryInput] = useState(categoryId)
    const [searchInput, setSearchInput] = useState(keyword)
    const composing = useRef(false)

    return (
        <form
            className="catalog-filters"
            role="search"
            aria-label="학습 검색"
            onSubmit={event => {
                event.preventDefault()
                if (!composing.current) {
                    const query = searchInput.trim()
                    onSearch(categoryInput, query)
                    setSearchInput(query)
                }
            }}
        >
            <label className="catalog-category">
                <span>분류</span>
                <span className="catalog-select">
                    <select value={categoryInput} onChange={event => setCategoryInput(event.target.value)}>
                        <option value="all">전체</option>
                        {exerciseGroups.map(item => <option value={item.id} key={item.id}>{item.label}</option>)}
                    </select>
                    <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 10 5 5 5-5" /></svg>
                </span>
            </label>
            <label className="catalog-search">
                <span className="sr-only">학습명을 입력하세요.</span>
                <input
                    type="search"
                    placeholder="학습명을 입력하세요."
                    value={searchInput}
                    onChange={event => setSearchInput(event.target.value)}
                    onCompositionStart={() => {
                        composing.current = true
                    }}
                    onCompositionEnd={event => {
                        composing.current = false
                        setSearchInput(event.currentTarget.value)
                    }}
                    onKeyDown={event => {
                        if (event.key === 'Enter' && (composing.current || event.nativeEvent.isComposing)) {
                            event.preventDefault()
                        }
                    }}
                />
            </label>
            <button className="primary-button catalog-query" type="submit">
                <svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="10.5" cy="10.5" r="6.5" /><path d="m16 16 4.5 4.5" /></svg>
                검색
            </button>
        </form>
    )
}
