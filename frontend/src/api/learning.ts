import { requestApi } from './client.ts'

export interface DailyLearning {
    learningDate: string
    exerciseId: string
    completed: boolean
    attempted: boolean
}

export function getDailyLearning(signal: AbortSignal) {
    return requestApi<DailyLearning>('/api/learning/today', { signal })
}

export interface LearningHistoryDay {
    learningDate: string
    submissionId: string | null
    solvedCount: number
}

export interface LearningHistory {
    learningDate: string
    completedToday: boolean
    currentStreak: number
    totalCompletedDays: number
    totalSolvedExercises: number
    year: number
    days: LearningHistoryDay[]
    attemptedDates: string[]
}

export function getLearningHistory(year: string, signal: AbortSignal) {
    const query = year ? `?year=${encodeURIComponent(year)}` : ''
    return requestApi<LearningHistory>(`/api/learning/history${query}`, { signal })
}
