import { useState } from 'react'
import type { ExerciseDetails } from '../../api/exercises'

function readDraft(key: string, starterCode: string) {
    try {
        return { code: localStorage.getItem(key) ?? starterCode, error: '' }
    } catch {
        return { code: starterCode, error: '브라우저 저장소를 사용할 수 없습니다.' }
    }
}

// 과제·버전·언어가 바뀌면 새 작업 화면에서 해당 초안으로 초기화
export function useCodeDraft(exercise: ExerciseDetails) {
    const key = `algosteady:${exercise.id}:${exercise.version}:${exercise.language}:draft`
    const [draft, setDraft] = useState(() => readDraft(key, exercise.starterCode))

    function updateCode(code: string) {
        try {
            localStorage.setItem(key, code)
            setDraft({ code, error: '' })
        } catch {
            setDraft({ code, error: '초안을 저장하지 못했습니다. 코드를 별도로 보관해 주세요.' })
        }
    }

    return { ...draft, updateCode }
}
