import { Navigate, Outlet } from 'react-router'
import type { Member } from '../api/auth'

interface ProtectedRouteProps {
    member: Member | null
    loading: boolean
    error?: string
}

export default function ProtectedRoute({ member, loading, error }: ProtectedRouteProps) {
    if (loading) {
        return <main className="workspace"><p role="status">로그인 상태를 확인하는 중입니다.</p></main>
    }
    // 인증 조회 오류는 공통 헤더 아래에서 한 번만 표시
    if (error) {
        return null
    }
    if (!member) {
        return <Navigate to="/login" replace />
    }

    return <Outlet key={member.id} context={member} />
}
