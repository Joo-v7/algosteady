import { getLanguageName, languages } from '../presentation/languagePresentation'

interface LanguageSelectProps {
    label: string
    value: string
    options?: string[]
    includeAll?: boolean
    onChange: (language: string) => void
}

export default function LanguageSelect({
    label, value, options = Object.keys(languages), includeAll = false, onChange
}: LanguageSelectProps) {
    return (
        <label className="language-select">
            <span className="catalog-select">
                <select aria-label={label} value={value} onChange={event => onChange(event.target.value)}>
                    {includeAll && <option value="">전체</option>}
                    {options.map(code => <option key={code} value={code}>{getLanguageName(code)}</option>)}
                </select>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="m7 10 5 5 5-5" /></svg>
            </span>
        </label>
    )
}
