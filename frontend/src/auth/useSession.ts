import { useEffect, useState } from 'react'
import { getCurrentMember } from '../api/auth'
import type { Member } from '../api/auth'

interface Session {
    member: Member | null
    error: string
}

// 탭 간에는 변경 신호만 공유하고 회원 정보는 현재 세션에서 다시 조회
export function useSession() {
    const [session, setSession] = useState<Session | null>(null)

    useEffect(() => {
        const channel = typeof BroadcastChannel === 'undefined' ? null : new BroadcastChannel('algosteady-session')
        let request: AbortController | undefined
        let initialized = false

        async function refresh() {
            request?.abort()
            request = new AbortController()
            const { signal } = request
            try {
                const member = await getCurrentMember(signal)
                if (signal.aborted) {
                    return
                }
                setSession({ member, error: '' })

                // OAuth 복귀·로그아웃 후 첫 조회만 알리고 다른 탭의 재조회는 전파하지 않음
                if (!initialized) {
                    initialized = true
                    channel?.postMessage('refresh')
                }
            } catch (error) {
                if (!signal.aborted && !initialized) {
                    const message = error instanceof Error ? error.message : '로그인 상태를 확인하지 못했습니다.'
                    setSession({ member: null, error: message })
                }
            }
        }

        function handlePageShow(event: PageTransitionEvent) {
            if (event.persisted) {
                void refresh()
            }
        }

        void refresh()
        channel?.addEventListener('message', refresh)
        window.addEventListener('focus', refresh)
        window.addEventListener('pageshow', handlePageShow)
        return () => {
            request?.abort()
            channel?.close()
            window.removeEventListener('focus', refresh)
            window.removeEventListener('pageshow', handlePageShow)
        }
    }, [])

    return session
}
