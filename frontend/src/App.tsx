import { useEffect, useState } from 'react'
import { Link, Navigate, Route, Routes } from 'react-router'
import { getCurrentMember, logout } from './api/auth'
import type { Member } from './api/auth'
import ProtectedRoute from './auth/ProtectedRoute'
import SiteHeader from './components/SiteHeader'
import ExerciseListPage from './pages/catalog/ExerciseListPage'
import ExercisePage from './pages/exercise/ExercisePage'
import SubmissionListPage from './pages/submission/SubmissionListPage'
import SubmissionDetailsPage from './pages/submission/SubmissionDetailsPage'
import LoginPage from './pages/LoginPage'
import MyPage from './pages/MyPage'

interface Session {
    member: Member | null
    error: string
}

function App() {
    // 조회 중인 상태와 비회원으로 확인된 상태를 구분
    const [session, setSession] = useState<Session | null>(null)
    const member = session?.member ?? null
    const authLoading = session === null
    const [logoutError, setLogoutError] = useState('')
    const [logoutBusy, setLogoutBusy] = useState(false)

    useEffect(() => {
        const controller = new AbortController()

        getCurrentMember(controller.signal)
            .then(result => {
                if (!controller.signal.aborted) {
                    setSession({ member: result, error: '' })
                }
            })
            .catch(error => {
                if (!controller.signal.aborted) {
                    setSession({ member: null, error: error.message })
                }
            })

        return () => controller.abort()
    }, [])

    async function handleLogout() {
        setLogoutBusy(true)
        setLogoutError('')
        try {
            await logout()
            window.location.replace('/exercises')
        } catch (error) {
            setLogoutError(error instanceof Error ? error.message : '로그아웃하지 못했습니다.')
            setLogoutBusy(false)
        }
    }

    const accountError = session?.error || logoutError
    const exercisePage = authLoading
        ? <main className="workspace"><p role="status">로그인 상태를 확인하는 중입니다.</p></main>
        : <ExercisePage key={member?.id ?? 'anonymous'} member={member} />

    return (
        <div className="app">
            <SiteHeader member={member} loading={authLoading} logoutBusy={logoutBusy} onLogout={handleLogout} />
            {accountError && <p className="account-error" role="alert">{accountError}</p>}

            {/* URL별 화면 연결 */}
            {logoutBusy ? (
                <main className="workspace"><p role="status">로그아웃 중입니다.</p></main>
            ) : (
                <Routes>
                    <Route path="/" element={<Navigate to="/exercises" replace />} />
                    <Route path="/exercises" element={<ExerciseListPage key={member?.id ?? 'anonymous'} />} />
                    <Route path="/login" element={member ? <Navigate to="/exercises" replace /> : <LoginPage />} />
                    <Route element={<ProtectedRoute member={member} loading={authLoading} error={session?.error} />}>
                        <Route path="/mypage" element={<MyPage />} />
                        <Route path="/exercises/:exerciseId/submissions" element={<SubmissionListPage />} />
                        <Route path="/submissions/:submissionId" element={<SubmissionDetailsPage />} />
                    </Route>
                    <Route path="/exercises/:exerciseId" element={exercisePage} />
                    <Route path="*" element={
                        <main className="workspace">
                            <section className="panel unavailable-page">
                                <h1>페이지를 찾을 수 없습니다.</h1>
                                <p>주소를 확인하거나 학습 목록으로 돌아가 주세요.</p>
                                <Link className="primary-button" to="/exercises">학습 목록으로</Link>
                            </section>
                        </main>
                    } />
                </Routes>
            )}
        </div>
    )
}

export default App
