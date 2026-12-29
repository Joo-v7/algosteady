import { useEffect, useState } from 'react'
import { useOutletContext, useSearchParams } from 'react-router'
import type { Member } from '../api/auth'
import { getCurrentMember, withdrawMember } from '../api/auth'
import { ApiError } from '../api/client'
import { getLearningHistory } from '../api/learning'
import type { LearningHistory } from '../api/learning'
import SubmissionHistory from '../components/SubmissionHistory'
import LearningCalendar from './LearningCalendar'
import { useSubmissions } from './submission/useSubmissions'

function MyPage() {
    const member = useOutletContext<Member>()
    const [searchParams, setSearchParams] = useSearchParams()
    const year = searchParams.get('year') ?? ''
    const [withdrawalBusy, setWithdrawalBusy] = useState(false)
    const [withdrawalError, setWithdrawalError] = useState('')
    const [result, setResult] = useState<{
        year: string
        history?: LearningHistory
        error?: string
    } | null>(null)
    const current = result?.year === year ? result : null
    const history = current?.history

    // 본인 학습 현황 조회 및 연도 변경·화면 이탈 시 요청 중단
    useEffect(() => {
        if (withdrawalBusy) {
            return
        }
        const controller = new AbortController()
        getLearningHistory(year, controller.signal)
            .then(history => {
                if (!controller.signal.aborted) {
                    setResult({ year, history })
                }
            })
            .catch(error => {
                if (controller.signal.aborted) {
                    return
                }
                if (error instanceof ApiError && error.status === 401) {
                    window.location.assign('/login')
                    return
                }
                const message = error instanceof Error ? error.message : '학습 기록을 조회하지 못했습니다.'
                setResult({ year, error: message })
            })
        return () => controller.abort()
    }, [year, withdrawalBusy])

    async function handleWithdraw() {
        if (!window.confirm('회원탈퇴 시 계정 정보, 제출 코드, 채점 결과, 학습 기록이 모두 삭제되며 복구할 수 없습니다. 탈퇴하시겠습니까?')) {
            return
        }
        setWithdrawalBusy(true)
        setWithdrawalError('')
        try {
            // 확인 창이 열린 동안 다른 탭에서 로그인 계정이 바뀌었는지 확인
            const currentMember = await getCurrentMember()
            if (currentMember?.id !== member.id) {
                window.location.replace('/exercises')
                return
            }
            await withdrawMember(member.id)
            window.location.replace('/exercises')
        } catch (error) {
            if (error instanceof ApiError && (error.status === 401 || error.status === 409)) {
                window.location.replace('/exercises')
                return
            }
            setWithdrawalError(error instanceof Error ? error.message : '회원탈퇴를 처리하지 못했습니다.')
            setWithdrawalBusy(false)
        }
    }

    return (
        <main className="workspace mypage-workspace">
            <section className="panel account-panel">
                <h1>마이페이지</h1>
                <p>{member.name ?? '회원'}님</p>
            </section>
            {!current && <p role="status">학습 기록을 불러오는 중입니다.</p>}
            {current?.error && <p role="alert">{current.error}</p>}
            {history && (
                <>
                    {/* 학습 현황 */}
                    <section className="panel learning-summary">
                        <h2>학습 현황</h2>
                        <dl className="learning-stats">
                            <div>
                                <dt>오늘의 학습</dt>
                                <dd data-completed={history.completedToday}>{history.completedToday ? '완료' : '미완료'}</dd>
                            </div>
                            <div><dt>연속 학습</dt><dd>{history.currentStreak}<small>일</small></dd></div>
                            <div><dt>누적 학습</dt><dd>{history.totalCompletedDays}<small>일</small></dd></div>
                            <div><dt>해결한 문제</dt><dd>{history.totalSolvedExercises}<small>개</small></dd></div>
                        </dl>
                    </section>
                    <LearningActivity
                        history={history}
                        onYearChange={nextYear => setSearchParams({ year: String(nextYear) })}
                    />
                </>
            )}
            <div className="withdrawal-actions">
                {withdrawalError && <p role="alert">{withdrawalError}</p>}
                <button className="withdrawal-button" disabled={withdrawalBusy} onClick={() => void handleWithdraw()}>{withdrawalBusy ? '탈퇴 처리 중…' : '회원탈퇴'}</button>
            </div>
        </main>
    )
}

interface LearningActivityProps {
    history: LearningHistory
    onYearChange: (year: number) => void
}

// 선택 날짜와 페이지는 마이페이지를 벗어나거나 연도를 바꾸면 초기화
function LearningActivity({ history, onYearChange }: LearningActivityProps) {
    const [selectedDate, setSelectedDate] = useState<string | null>(null)

    return (
        <>
            <LearningCalendar
                history={history}
                selectedDate={selectedDate}
                onSelectDate={setSelectedDate}
                onYearChange={onYearChange}
            />
            {selectedDate && <DailySubmissions key={selectedDate} date={selectedDate} />}
        </>
    )
}

function DailySubmissions({ date }: { date: string }) {
    const [page, setPage] = useState(0)
    const history = useSubmissions({ learningDate: date }, page, setPage)

    return (
        <section className="panel submission-history">
            <h2>제출 기록</h2>
            <SubmissionHistory {...history} showExercise onPageChange={setPage} />
        </section>
    )
}

export default MyPage
