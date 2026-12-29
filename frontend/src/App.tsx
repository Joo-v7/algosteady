import { useState } from 'react'
import { Link, Navigate, Outlet, Route, Routes } from 'react-router'
import { logout } from './api/auth'
import { useSession } from './auth/useSession'
import ProtectedRoute from './auth/ProtectedRoute'
import SiteFooter from './components/SiteFooter'
import SiteHeader from './components/SiteHeader'
import ExerciseListPage from './pages/catalog/ExerciseListPage'
import ExercisePage from './pages/exercise/ExercisePage'
import SubmissionListPage from './pages/submission/SubmissionListPage'
import SubmissionDetailsPage from './pages/submission/SubmissionDetailsPage'
import LoginPage from './pages/LoginPage'
import MyPage from './pages/MyPage'

function App() {
    const session = useSession()
    const member = session?.member ?? null
    const authLoading = session === null
    const [logoutError, setLogoutError] = useState('')
    const [logoutBusy, setLogoutBusy] = useState(false)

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
                    <Route path="/login" element={member ? <Navigate to="/exercises" replace /> : <LoginPage />} />
                    <Route element={<WorkspaceLayout />}>
                        <Route path="/exercises" element={<ExerciseListPage key={member?.id ?? 'anonymous'} />} />
                        <Route element={<ProtectedRoute member={member} loading={authLoading} error={session?.error} />}>
                            <Route path="/mypage" element={<MyPage />} />
                            <Route path="/exercises/:exerciseId/submissions" element={<SubmissionListPage />} />
                            <Route path="/submissions/:submissionId" element={<SubmissionDetailsPage />} />
                        </Route>
                        <Route path="/exercises/:exerciseId" element={exercisePage} />
                    </Route>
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

// 학습·회원 화면에만 공통 푸터 표시
function WorkspaceLayout() {
    return (
        <>
            <Outlet />
            <SiteFooter />
        </>
    )
}

export default App
