import assert from 'node:assert/strict'
import { test } from 'node:test'
import { formatLanguageStandard, formatStepText, getLanguageName } from '../src/presentation/languagePresentation.ts'

test('과제 응답의 언어 표준을 표시하고 알 수 없는 언어도 원래 코드를 유지한다', () => {
    assert.equal(formatLanguageStandard('c', 'c17'), 'C17')
    assert.equal(formatLanguageStandard('python', 'python3.14'), 'Python 3.14')
    assert.equal(formatLanguageStandard('python', 'python3.15'), 'Python 3.15')
    assert.equal(getLanguageName('java'), 'java')
})

test('투 포인터의 반환 쌍과 퀸의 열 배열을 선택한 언어에 맞게 표시한다', () => {
    assert.equal(formatStepText('{2, 4}', 'c', 'two-pointer'), '{2, 4}')
    assert.equal(formatStepText('반환값 = {2, 4}', 'python', 'two-pointer'), '반환값 = (2, 4)')
    assert.equal(formatStepText('{-1, -1}', 'python', 'two-pointer'), '(-1, -1)')
    assert.equal(formatStepText('columns = {1, 3, 0, 2}', 'python', 'backtracking'), 'columns = [1, 3, 0, 2]')
    assert.equal(formatStepText('columns = {-1, -1}', 'c', 'backtracking'), 'columns = {-1, -1}')
})

test('학습 단계의 변수와 빈 노드는 해당 언어와 분류에 맞게 변환한다', () => {
    assert.equal(formatStepText('g->n = 0', 'python', 'graph'), 'g.n = 0')
    assert.equal(formatStepText('sorted → list', 'python', 'sort'), 'buffer → values')
    assert.equal(formatStepText('root = NULL', 'python', 'tree'), 'root = None')
    assert.equal(formatStepText('root = NULL', 'c', 'tree'), 'root = NULL')
})
