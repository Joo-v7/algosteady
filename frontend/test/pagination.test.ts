import assert from 'node:assert/strict'
import { test } from 'node:test'
import { getPageNumbers } from '../src/components/getPageNumbers.ts'

test('페이지 번호는 처음·중간·마지막에서 유효 범위를 유지한다', () => {
    assert.deepEqual(getPageNumbers(1, 7, 5), [1, 2, 3, 4, 5])
    assert.deepEqual(getPageNumbers(4, 7, 5), [2, 3, 4, 5, 6])
    assert.deepEqual(getPageNumbers(7, 7, 5), [3, 4, 5, 6, 7])
    assert.deepEqual(getPageNumbers(4, 7, 3), [3, 4, 5])
    assert.deepEqual(getPageNumbers(7, 7, 3), [5, 6, 7])
    assert.deepEqual(getPageNumbers(1, 1, 5), [1])
    assert.deepEqual(getPageNumbers(1, 0, 5), [])
})

test('데스크톱 번호 범위 안에 모바일의 현재 페이지와 주변 번호가 포함된다', () => {
    for (let total = 2; total <= 12; total++) {
        for (let page = 1; page <= total; page++) {
            const desktop = getPageNumbers(page, total, 5)
            const mobile = getPageNumbers(page, total, 3)

            assert.equal(desktop.length, Math.min(5, total))
            assert.equal(mobile.length, Math.min(3, total))
            assert.ok(mobile.includes(page))
            assert.ok(mobile.every(number => desktop.includes(number)))
        }
    }
})
