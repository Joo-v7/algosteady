import type { ExerciseCategory, Language } from '../api/exercises.ts'

export const languages = {
    c: { name: 'C', filename: 'submission.c', nullLabel: 'NULL' },
    python: { name: 'Python', filename: 'submission.py', nullLabel: 'None' }
} satisfies Record<Language, { name: string, filename: string, nullLabel: string }>

export function isLanguage(code: string): code is Language {
    return Object.hasOwn(languages, code)
}

export function getLanguageName(code: string) {
    return isLanguage(code) ? languages[code].name : code
}

// 표준 버전은 과제 응답에서 읽고 이름과 버전 사이의 공백만 조정
export function formatLanguageStandard(code: Language, standard: string) {
    const version = standard.slice(code.length)
    const separator = code === 'python' ? ' ' : ''
    return languages[code].name + separator + version
}

// 공통 학습 단계에서 언어에 따라 달라지는 변수와 자료형 표기만 변환
export function formatStepText(text: string, language: Language, category: ExerciseCategory) {
    if (language !== 'python') {
        return text
    }
    const value = text.replaceAll('NULL', languages.python.nullLabel)
    switch (category) {
        case 'sort':
        case 'search':
            return value.replace(/\blist\b/g, 'values').replace(/\bsorted\b/g, 'buffer')
        case 'graph':
            return value.replaceAll('g->', 'g.').replace(/\benqueue\(/g, 'queue.append(').replaceAll('dequeue()', 'queue.popleft()')
        case 'two-pointer':
            return value.replace(/\{(-?\d+,\s*-?\d+)\}/g, '($1)')
        case 'backtracking':
            return value.replace(/\{([-\d,\s]+)\}/g, '[$1]')
        default:
            return value
    }
}
