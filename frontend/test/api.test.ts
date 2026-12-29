import assert from 'node:assert/strict'
import { test } from 'node:test'
import { withdrawMember } from '../src/api/auth.ts'
import { createSubmission, getDailySubmissions, getSubmissions } from '../src/api/submissions.ts'
import { createRun } from '../src/api/runs.ts'
import { ApiError, requestApi } from '../src/api/client.ts'

test('정상 API 응답의 JSON을 반환한다', async context => {
    context.mock.method(globalThis, 'fetch', async () => new Response(JSON.stringify({ jobId: 'job' }), { status: 202 }))
    assert.deepEqual(await requestApi('/api/submissions'), { jobId: 'job' })
})

test('예제 실행은 CSRF 조회와 POST 한 번으로 결과를 받는다', async context => {
    const calls: string[] = []
    const response = { preparation: { status: 'SUCCEEDED' }, test: { passed: true } }
    context.mock.method(globalThis, 'fetch', async (url: string, options?: RequestInit) => {
        calls.push(url)
        if (url === '/api/auth/csrf') {
            return Response.json({ headerName: 'X-CSRF-TOKEN', token: 'token' })
        }
        assert.equal(options?.method, 'POST')
        return Response.json(response)
    })
    const result = await createRun({
        exerciseId: 'stack-array', contentVersion: '1', language: 'c', code: 'code', exampleId: 'public-example'
    }, new AbortController().signal)
    assert.deepEqual(result, response)
    assert.deepEqual(calls, ['/api/auth/csrf', '/api/runs'])
})

test('HTTP 오류의 상태와 서버 메시지를 함께 보존한다', async context => {
    for (const status of [404, 500]) {
        const mock = context.mock.method(globalThis, 'fetch', async () => new Response(JSON.stringify({ message: '조회 실패' }), { status }))
        await assert.rejects(requestApi('/api/jobs/job'), error => {
            assert.ok(error instanceof ApiError)
            assert.equal(error.status, status)
            assert.equal(error.message, '조회 실패')
            return true
        })
        mock.mock.restore()
    }
})

test('JSON이 아닌 오류 응답도 HTTP 상태를 보존한다', async context => {
    context.mock.method(globalThis, 'fetch', async () => new Response('unavailable', { status: 503 }))
    await assert.rejects(requestApi('/api/jobs/job'), error => error instanceof ApiError && error.status === 503)
})

test('통신 실패를 없는 작업의 HTTP 오류로 바꾸지 않는다', async context => {
    const failure = new TypeError('Failed to fetch')
    context.mock.method(globalThis, 'fetch', async () => { throw failure })
    await assert.rejects(requestApi('/api/jobs/job'), error => error === failure && !(error instanceof ApiError))
})

test('변경 요청마다 현재 세션의 CSRF 토큰을 받고 기존 헤더·본문을 보존한다', async context => {
    let token = 0
    const requests: { url: string; headers: Headers; body: BodyInit | null | undefined }[] = []
    context.mock.method(globalThis, 'fetch', async (url: string, options?: RequestInit) => {
        if (url === '/api/auth/csrf') {
            token++
            return new Response(JSON.stringify({ headerName: 'X-CSRF-TOKEN', token: `token-${token}` }))
        }
        requests.push({ url, headers: new Headers(options?.headers), body: options?.body })
        return new Response(null, { status: 204 })
    })

    const body = JSON.stringify({ code: 'int main() {}' })
    await requestApi('/api/runs', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body })
    await requestApi('/api/auth/logout', { method: 'POST' })
    await requestApi('/api/auth/me', { method: 'DELETE' })

    assert.equal(token, 3)
    assert.equal(requests[0].headers.get('X-CSRF-TOKEN'), 'token-1')
    assert.equal(requests[0].headers.get('Content-Type'), 'application/json')
    assert.equal(requests[0].body, body)
    assert.equal(requests[1].headers.get('X-CSRF-TOKEN'), 'token-2')
    assert.equal(requests[2].headers.get('X-CSRF-TOKEN'), 'token-3')
})

test('탈퇴와 제출은 화면의 회원 ID를 CSRF 헤더와 함께 보낸다', async context => {
    const requests: string[] = []
    context.mock.method(globalThis, 'fetch', async (url: string, options: RequestInit) => {
        if (url === '/api/auth/csrf') {
            return Response.json({ headerName: 'X-CSRF-TOKEN', token: 'token' })
        }
        const headers = new Headers(options.headers)
        assert.equal(headers.get('X-Expected-Member-Id'), 'member-a')
        assert.equal(headers.get('X-CSRF-TOKEN'), 'token')
        requests.push(`${options.method} ${url}`)
        return new Response(null, { status: 204 })
    })

    const source = { exerciseId: 'stack-array', contentVersion: '1', language: 'c', code: 'code' }
    await createSubmission(source, 'member-a', new AbortController().signal)
    await withdrawMember('member-a')
    assert.deepEqual(requests, ['POST /api/submissions', 'DELETE /api/auth/me'])
})

test('CSRF 토큰 조회 실패 시 변경 요청을 보내지 않는다', async context => {
    const calls: string[] = []
    context.mock.method(globalThis, 'fetch', async (url: string) => {
        calls.push(url)
        return new Response(JSON.stringify({ message: '토큰 조회 실패' }), { status: 503 })
    })

    await assert.rejects(requestApi('/api/runs', { method: 'POST' }), error => error instanceof ApiError && error.status === 503)
    assert.deepEqual(calls, ['/api/auth/csrf'])
})

test('제출 기록은 선택한 언어와 0부터 시작하는 서버 페이지 번호를 유지한다', async context => {
    const controller = new AbortController()
    const requests: string[] = []
    context.mock.method(globalThis, 'fetch', async (url: string, options: RequestInit) => {
        requests.push(url)
        assert.equal(options.signal, controller.signal)
        return Response.json({ content: [], totalPages: 0 })
    })

    await getSubmissions('stack-array', 0, controller.signal, 'python')
    await getSubmissions('stack-array', 2, controller.signal, 'python')

    assert.deepEqual(requests, [
        '/api/submissions?exerciseId=stack-array&language=python&page=0',
        '/api/submissions?exerciseId=stack-array&language=python&page=2'
    ])
})

test('전체 언어는 언어 조건을 생략하고 학습일 조회에는 과제 조건을 보내지 않는다', async context => {
    const requests: string[] = []
    context.mock.method(globalThis, 'fetch', async (url: string) => {
        requests.push(url)
        return Response.json({ content: [], totalPages: 0 })
    })

    const { signal } = new AbortController()
    await getSubmissions('sort-quick', 0, signal)
    await getDailySubmissions('2026-12-29', 1, signal)
    assert.deepEqual(requests, [
        '/api/submissions?exerciseId=sort-quick&page=0',
        '/api/submissions?learningDate=2026-12-29&page=1'
    ])
})
