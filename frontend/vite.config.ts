import { fileURLToPath } from 'node:url'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Monaco가 상대 경로로 가져오는 내장 DOMPurify를 npm 보안 패치 버전으로 교체
const monacoAlias = {
    './dompurify/dompurify.js': fileURLToPath(import.meta.resolve('dompurify')),
}

export default defineConfig({
    plugins: [react()],
    resolve: { alias: monacoAlias },
    // 개발 서버의 의존성 사전 번들에도 같은 경로 적용
    optimizeDeps: {
        rolldownOptions: {
            resolve: { alias: monacoAlias },
        },
    },
    server: {
        port: 5173,
        strictPort: true, // 포트가 사용 중이면 다른 포트로 전환하지 않는다.
        proxy: {
            '/api': {
                target: 'http://localhost:9090',
            },
            '/oauth2': {
                target: 'http://localhost:9090',
            },
            '/login/oauth2': {
                target: 'http://localhost:9090',
            },
        },
    },
})
