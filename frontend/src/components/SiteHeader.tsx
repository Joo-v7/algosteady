import { Link, NavLink } from 'react-router'
import type { Member } from '../api/auth'

interface SiteHeaderProps {
    member: Member | null
    loading: boolean
    logoutBusy: boolean
    onLogout: () => void
}

export default function SiteHeader({ member, loading, logoutBusy, onLogout }: SiteHeaderProps) {
    return (
        <header className="site-header">
            <Link className="brand" to="/exercises" aria-label="AlgoSteady 홈">
                <img className="brand-mark" src="/algosteady-mark.svg" alt="" width="36" height="36" />
                AlgoSteady
            </Link>
            <nav className="header-links" aria-label="주 메뉴">
                <NavLink className="header-nav" to="/exercises" end>홈</NavLink>
                {loading && <span className="header-nav" role="status">로그인 확인 중</span>}
                {!loading && !member && <NavLink className="header-nav" to="/login">로그인</NavLink>}
                {member && (
                    <>
                        <NavLink className="header-nav" to="/mypage">마이페이지</NavLink>
                        <button className="header-nav" disabled={logoutBusy} onClick={onLogout}>로그아웃</button>
                    </>
                )}
            </nav>
        </header>
    )
}
