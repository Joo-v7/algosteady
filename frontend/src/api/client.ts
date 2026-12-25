// 응답 상태를 보존해 없는 작업과 일시적인 조회 실패 구분
export class ApiError extends Error {
    readonly status: number

    constructor(message: string, status: number) {
        super(message)
        this.name = 'ApiError'
        this.status = status
    }
}

// API 요청 및 공통 오류 응답 처리
export async function requestApi<T>(url: string, options?: RequestInit): Promise<T> {
    const method = options?.method?.toUpperCase() ?? 'GET'
    const headers = new Headers(options?.headers)

    // 로그인·로그아웃으로 바뀐 세션에 맞춰 변경 요청 직전 CSRF 토큰 조회
    if (method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS') {
        const csrf = await requestApi<{ headerName: string; token: string }>('/api/auth/csrf', { signal: options?.signal })
        headers.set(csrf.headerName, csrf.token)
    }

    const response = await fetch(url, { ...options, headers })

    if (!response.ok) {
        const error = await response.json().catch(() => null)
        throw new ApiError(error?.message ?? '서버에 연결하지 못했습니다.', response.status)
    }

    if (response.status === 204) {
        return undefined as T
    }

    return response.json()
}
