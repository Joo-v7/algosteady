# AlgoSteady API

로컬 기본 주소는 `http://localhost:9090/api`다.

로그인 없이 [학습 목록](http://localhost:9090/api/exercises)을 조회하거나 공개 예제를 실행할 수 있다.

코드를 제출하려면 로그인한 뒤 [CSRF 헤더](#세션과-csrf)를 포함해 `POST /submissions`를 호출한다.

[엔드포인트](#엔드포인트) · [인증과 변경 요청](#인증과-변경-요청) · [실행·제출 본문](#실행제출-본문) · [오늘의 학습·완료 기록](#오늘의-학습완료-기록) · [콘텐츠·제출 응답](#콘텐츠제출-응답) · [작업 결과](#작업-결과) · [오류 응답](#오류-응답)

<br>

## 엔드포인트

표의 경로는 기본 주소를 기준으로 하며, 별도 표시가 없는 쿼리 매개변수는 필수다.

요청과 응답 본문은 JSON 형식이며 `204` 응답에는 본문이 없다.

| 기능 | 메서드와 경로 | 접근 | 입력 | 성공 응답 |
| --- | --- | --- | --- | --- |
| 로그인 수단 | `GET /auth/providers` | 공개 | 없음 | 200, 제공자 배열 |
| 현재 회원 | `GET /auth/me` | 로그인 | 없음 | 200, `id`, `name`, `email` |
| CSRF 토큰 | `GET /auth/csrf` | 공개 | 없음 | 200, `headerName`, `token` |
| 로그아웃 | `POST /auth/logout` | 현재 세션 | CSRF 헤더 | 204 |
| 회원 탈퇴 | `DELETE /auth/me` | 로그인 | CSRF 헤더·회원 확인 헤더 | 204 |
| 학습 분류 | `GET /exercises/categories` | 공개 | 없음 | 200, 분류 배열 |
| 학습 목록 | `GET /exercises` | 공개 | 없음 | 200, 학습 항목 요약 배열 |
| 학습 상세 | `GET /exercises/{exerciseId}` | 공개 | `language` | 200, 상세 정보 |
| 기준 코드 | `GET /exercises/{exerciseId}/reference` | 공개 | `language`, `contentVersion` | 200, 기준 코드 |
| 오늘의 학습 | `GET /learning/today` | 공개 | 없음 | 200, 배정·본인 상태 |
| 학습 현황·기록 | `GET /learning/history` | 로그인 | `year` (선택) | 200, 현황·연도별 제출 및 해결 기록 |
| 예제 실행 | `POST /runs` | 공개 | 실행 본문·CSRF 헤더 | 200, `preparation`, `test` |
| 제출 | `POST /submissions` | 로그인 | 제출 본문·CSRF 헤더·회원 확인 헤더(선택) | 202, `submissionId`, `jobId` |
| 작업 조회 | `GET /jobs/{jobId}` | 로그인 | 없음 | 200, 본인 채점 결과 |
| 제출 목록 | `GET /submissions` | 로그인 | [과제별 또는 날짜별 조회 조건](#제출-목록-조회) | 200, 본인 제출 페이지 |
| 제출 상세 | `GET /submissions/{submissionId}` | 로그인 | 없음 | 200, 본인 제출·채점 결과 |

<br>

### 과제와 언어 선택

1. `GET /exercises`에서 과제의 `id`와 `languages`를 확인한다.
2. `languages` 중 하나를 골라 `GET /exercises/{exerciseId}?language=python`처럼 상세 정보를 요청한다.
3. 실행하거나 제출할 때는 상세 응답의 `version`을 `contentVersion`에 넣는다.

현재 지원하는 언어 코드는 `c`와 `python`이다.

<br>

## 인증과 변경 요청

<br>

### Google 로그인

1. `GET /auth/providers`로 제공자의 `id`, `name`, `authorizationUrl`을 조회한다.
2. 브라우저에서 `authorizationUrl`(`/oauth2/authorization/{registrationId}`)을 연다.
3. 제공자가 `/login/oauth2/code/{registrationId}`로 인증 결과를 보낸다.

| 로그인 결과 | 이동 경로 |
| --- | --- |
| 성공 | `/exercises` |
| 실패·취소 | `/login?error=oauth` |

두 OAuth 경로는 사이트 루트에서 시작하므로 앞에 `/api`를 붙이지 않는다.

<br>

### 세션과 CSRF

- **세션 쿠키** — `ALGOSTEADY_SESSION` (`HttpOnly`, `SameSite=Lax`)
- **유효 시간** — 마지막 요청부터 30분
- **동시 로그인** — 계정당 세션 한 개
- **회원 식별** — 인증 세션의 회원 ID 사용

비회원의 예제 실행을 포함해 모든 POST·DELETE 요청에는 CSRF 헤더가 필요하다.

1. 요청 직전에 `GET /auth/csrf`를 호출한다.
2. 응답의 `headerName`을 헤더 이름으로, `token`을 값으로 전송한다.

<br>

### 회원 확인 헤더

다른 탭에서 계정이 바뀌었는지 확인하려면 화면에 표시된 회원의 UUID를 `X-Expected-Member-Id`에 담아 보낸다.

| 요청 | 헤더 사용 |
| --- | --- |
| `DELETE /auth/me` | 필수 |
| `POST /submissions` | 선택 (웹 화면에서는 항상 전송) |

- **400** — 필수 헤더 누락 또는 UUID 형식 오류
- **409** — 헤더의 회원 ID와 로그인한 회원 ID가 다름

<br>

### 작업 조회 권한

제출한 회원만 자신의 채점 결과를 조회할 수 있다.

로그인하지 않으면 `401`을, 다른 회원의 작업이나 존재하지 않는 ID를 조회하면 `404`를 반환한다.

<br>

### 로그아웃과 탈퇴

| 동작 | 처리 결과 |
| --- | --- |
| 로그아웃 | 현재 세션 종료 |
| 회원 탈퇴 | 계정과 본인의 제출 코드·채점 결과·학습 기록 삭제 및 로그인 세션 만료 |
| 탈퇴 후 같은 제공자 계정으로 로그인 | 과거 기록이 없는 새 회원으로 등록 |

<br>

## 실행·제출 본문

<br>

### 공개 예제 실행

`POST /runs`는 선택한 과제의 공개 예제 하나를 실행한다.

[로컬 학습 목록](http://localhost:5173/exercises)을 연 브라우저의 개발자 도구 콘솔에서 다음 예제를 실행할 수 있다.

[이진 탐색 · 반복](../content/search-binary-iterative/exercise.json)의 기준 코드를 가져와 로그인 없이 공개 예제를 실행한다.

```js
const exerciseId = 'search-binary-iterative'
const language = 'python'
const path = '/api/exercises/' + exerciseId
const detail = await fetch(path + '?language=' + language).then(r => r.json())
const query = new URLSearchParams({ language, contentVersion: detail.version })
const reference = await fetch(path + '/reference?' + query).then(r => r.json())

const body = {
    exerciseId,
    language,
    contentVersion: detail.version,
    exampleId: detail.publicExamples[0].id,
    code: reference.code
}

const csrf = await fetch('/api/auth/csrf').then(r => r.json())
const response = await fetch('/api/runs', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [csrf.headerName]: csrf.token },
    body: JSON.stringify(body)
})
console.log(response.status, await response.json())
```

정상 실행 시 `test.passed`는 `true`이고 `test.actual.stdout`에는 `SEARCH 7`과 `SEARCH -1`이 두 줄로 담긴다.

<br>

### 전체 테스트 제출

로그인 후 위 `body`에서 `exampleId`를 빼고 `POST /submissions`로 보내면 전체 테스트를 채점한다.

제출 직전에 [CSRF 토큰](#세션과-csrf)을 다시 조회한다.

서버가 요청을 접수하면 `202 Accepted`와 함께 다음 형식으로 응답한다.

```json
{
  "submissionId": "e421b64e-4128-4c3e-a170-01c24dc27926",
  "jobId": "e421b64e-4128-4c3e-a170-01c24dc27926"
}
```

[두 ID는 같은 UUID](architecture.md#제출-id와-작업-id)를 사용한다.

- **채점 진행 상황** — `GET /jobs/{jobId}`
- **저장된 코드와 결과** — `GET /submissions/{submissionId}`

<br>

### 입력 조건

| 필수 공통 필드 | 타입 | 의미 |
| --- | --- | --- |
| `exerciseId` | string | 선택한 실습 ID |
| `contentVersion` | string | 학습 상세에서 받은 `version` |
| `language` | string | 구현 언어 코드 |
| `code` | string | 사용자가 작성한 코드 |

예제 실행에는 `publicExamples[].id` 중 하나를 문자열 필드 `exampleId`로 함께 보낸다.

테스트 입력과 기대 출력, 함수를 호출할 코드는 서버가 해당 버전에서 읽는다.

다음 입력은 접수 전에 `400`으로 거절한다.

- 필수 필드 누락, 빈 문자열 또는 공백뿐인 값
- 코드에 포함된 NUL 문자(`U+0000`) 또는 짝이 맞지 않는 UTF-16 서로게이트

소스에 역슬래시와 숫자로 적은 `\0`은 허용한다.

<br>

## 오늘의 학습·완료 기록

<br>

### 오늘의 학습 조회

`GET /learning/today`는 현재 학습일에 처음 배정한 과제를 반환한다.

[학습일](architecture.md#오늘의-학습)은 한국 시간 오전 6시에 시작한다.

| 필드 | 의미 |
| --- | --- |
| `learningDate` | 학습 날짜 (`YYYY-MM-DD`) |
| `exerciseId` | 해당 날짜에 배정된 과제 ID |
| `attempted` | 해당 학습일에 배정 과제를 제출한 기록이 있는지 여부 |
| `completed` | 해당 학습일에 배정 과제의 전체 채점을 통과했는지 여부 |

비회원에게는 `attempted`와 `completed`가 모두 `false`다.

<br>

### 오늘의 학습 완료 조건

지정 과제의 모든 테스트를 처음 통과하면 `completed`가 `true`로 바뀐다.

오전 6시 전에 접수한 제출은 채점이 늦게 끝나도 전날 기록에 반영한다.

예제 실행, 기준 코드 열람, 다른 과제의 정답은 지정 과제의 완료 여부에 영향을 주지 않는다.

<br>

### 연도별 학습 기록 조회

`GET /learning/history?year=2026`은 본인의 현재 학습 현황과 2026년 달력 기록을 반환한다.

**학습 일수에는 지정 과제 외의 문제를 해결한 날도 포함한다.**

| 현황 필드 | 집계 기준 |
| --- | --- |
| `learningDate` | 서버의 현재 학습일 |
| `completedToday` | 오늘의 지정 과제 완료 여부 |
| `currentStreak` | 오늘부터 거슬러 센 연속 학습 일수 (오늘 정답이 없으면 어제부터 계산) |
| `totalCompletedDays` | 오늘까지 한 문제 이상 해결한 학습일 수 |
| `totalSolvedExercises` | 오늘까지 해결한 과제 수 (언어·버전 중복 제외) |

`year`는 1부터 현재 학습 연도까지 지정할 수 있으며 기본값은 현재 학습 연도다.

선택한 연도는 `days`와 `attemptedDates`에만 적용하며 두 목록 모두 최신순이다.

| 달력 필드 | 의미 |
| --- | --- |
| `year` | 조회 연도 |
| `days[].learningDate` | 한 문제 이상 해결한 학습일 |
| `days[].submissionId` | 해당 학습일의 첫 정답 제출 ID |
| `days[].solvedCount` | 해당 학습일에 해결한 서로 다른 과제 수 |
| `attemptedDates` | 제출했지만 한 문제도 해결하지 못한 학습일 목록 |

<br>

## 콘텐츠·제출 응답

| 응답 | 필드 |
| --- | --- |
| 학습 분류 | `id`, `label`, `categories`(소속 콘텐츠 분류 코드 배열) |
| 학습 항목 요약 | `id`, `contentVersion`, `title`, `description`, `category`, `languages`, `contract`, `criteria` |
| 학습 상세 | `id`, `version`, `title`, `description`, `category`, `language`, `languages`, `standard`, `learning`, `contract`, `criteria`, `starterCode`, `publicExamples` |
| 기준 코드 | `exerciseId`, `contentVersion`, `language`, `code` |
| 제출 페이지 | `content`(제출 요약 배열), `page`, `size`, `totalElements`, `totalPages` |
| 제출 요약 | `submissionId`, `exerciseId`, `contentVersion`, `language`, `submittedAt`, `job` |
| 작업 요약 | `jobId`, `status`, `exerciseTitle`, `preparationStatus`, `passedCriteria`, `totalCriteria` |
| 제출 상세 | 제출 메타데이터와 `code`, 전체 작업 결과 `job` |

<br>

### 학습 목록과 상세 조회

`GET /exercises`는 과제별 최신 버전을 전체 배열로 반환한다.

상세 응답의 `publicExamples`에는 공개 예제의 `id`, `description`, `input`, `expected`만 담긴다.

기준 코드는 `GET /exercises/{exerciseId}/reference`에 `language`와 `contentVersion`을 지정해 따로 조회한다.

함수 호출 코드와 나머지 테스트는 학습 상세에 포함하지 않는다.

본인이 제출한 코드의 채점 결과에서는 처리된 테스트의 입력, 기대 출력, 실제 출력을 확인할 수 있다.

<br>

### 제출 목록 조회

`GET /submissions`는 **과제와 학습일 중 한 가지 조건**으로 본인의 제출을 조회한다.

| 조회 범위 | 요청 예시 |
| --- | --- |
| 과제별 전체 제출 | `GET /submissions?exerciseId=search-binary-iterative` |
| 과제별 특정 언어 | `GET /submissions?exerciseId=search-binary-iterative&language=python` |
| 학습일의 모든 제출 | `GET /submissions?learningDate=2026-12-22` |

12월 22일 기록에는 한국 시간 22일 오전 6시부터 23일 오전 6시 직전까지 접수한 정답과 오답이 모두 포함된다.

접수 시각이 최신인 제출부터 보여 주고, 시각이 같으면 제출 ID의 내림차순으로 정렬한다.

| 선택 매개변수 | 기본값 | 범위 |
| --- | --- | --- |
| `page` | 0 | 0 이상 |
| `size` | 10 | 1~20 |
| `language` | 전체 | 과제별 조회에서만 사용 |

결과가 없거나 마지막 페이지를 넘기면 `content`는 빈 배열이다.

각 제출의 `job.exerciseTitle`은 제출 당시의 제목이다.

컴파일이나 문법 검사 전에 작업이 중단되면 `job.preparationStatus`는 `null`이다.

**400 응답 조건**

- 조회 조건 누락 또는 빈 `exerciseId`
- `learningDate`와 `exerciseId` 또는 `language`를 함께 지정
- 날짜 형식(`YYYY-MM-DD`) 오류, 연도가 1 미만인 날짜 또는 미래 학습일
- 지원하지 않는 언어 코드 또는 범위를 벗어난 페이지 번호·크기

<br>

## 작업 결과

<br>

### 공개 예제 실행 응답

`POST /runs`는 컴파일이나 문법 검사를 거쳐 선택한 예제 하나의 결과를 바로 반환한다.

| 필드 | 의미 |
| --- | --- |
| `preparation` | 컴파일·문법 검사 결과인 `status`, `stdout`, `stderr`, `exitCode`, `message` |
| `test` | 아래 `tests[]`의 한 항목과 같은 형식의 예제 결과와 통과 여부 |

오답이나 컴파일 실패에도 HTTP 상태 코드는 `200`이다.

컴파일이나 문법 검사에 실패하면 `test.actual.status`는 `NOT_EXECUTED`다.

예제 실행은 작업 ID를 발급하지 않고 코드와 결과도 DB에 저장하지 않는다.

<br>

### 제출 채점 결과

`POST /submissions`가 반환한 `jobId`로 `GET /jobs/{jobId}`를 호출한다.

- **대기·채점 중** — 서버 메모리에서 진행 상황 조회
- **채점 종료 후** — DB에 저장된 결과를 제출 목록과 상세에 표시
- **저장 전 서버 재시작** — 작업이 유실되면 `404` 반환

<br>

#### 진행 상태와 조회 종료

| 작업 상태 | 의미 |
| --- | --- |
| `QUEUED` | 접수 후 대기 중 |
| `RUNNING` | 컴파일·문법 검사 또는 테스트 진행 중 |
| `COMPLETED` | 처리 완료 (컴파일 실패·오답·시간 초과 포함) |
| `FAILED` | 서버·실행 환경 장애 또는 작업 중단 |

**`COMPLETED`만으로는 정답 여부를 알 수 없다.**

테스트별 통과 여부는 `tests[].passed`, 채점 기준별 결과는 `criteria[].status`에서 확인한다.

`QUEUED` 또는 `RUNNING`일 때만 다시 조회한다.

웹 화면에서는 응답을 받은 뒤 500ms 후에 다음 요청을 보낸다.

<br>

#### 작업 필드

| 필드 | 내용 |
| --- | --- |
| `jobId`, `exerciseId`, `exerciseTitle`, `contentVersion`, `language` | 작업과 실습 정보 |
| `code`, `kind` | 제출 원본 코드와 작업 유형 (`GRADING`) |
| `exampleId` | 제출은 항상 `null` |
| `status`, `message` | 작업 상태와 장애·중단 사유 |
| `queuedAt`, `startedAt`, `completedAt` | 등록·시작·종료 시각, 아직 시작하거나 종료하지 않았다면 해당 시각은 `null` |
| `preparation` | 준비 상태·표준 출력·오류 출력·종료 코드·메시지, 준비 전에는 `null` |
| `tests` | 현재까지 처리한 테스트 결과 배열 |
| `criteria` | 채점 기준별 진행 상황 배열 |

<br>

### 테스트와 채점 기준의 세부 필드

| 항목 | 필드 |
| --- | --- |
| `tests[]` | `testId`, `criterionId`, `description`, `input`, `expected`, `actual`, `passed` |
| `expected` | `stdout`, `exitCode`, `stderrRequired` |
| `actual` | `testId`, `status`, `stdout`, `stderr`, `exitCode`, `executionTimeNanos`, `message` |
| `criteria[]` | `criterionId`, `title`, `description`, `status`, `totalTests`, `completedTests`, `passedTests` |

- **준비 상태** — `SUCCEEDED`, `FAILED`, `TIME_LIMIT_EXCEEDED`, `OUTPUT_LIMIT_EXCEEDED`, `ENVIRONMENT_ERROR`
- **테스트 실행 상태** — `COMPLETED`, `TIME_LIMIT_EXCEEDED`, `OUTPUT_LIMIT_EXCEEDED`, `ENVIRONMENT_ERROR`, `NOT_EXECUTED`
- **실행 시간** — `executionTimeNanos`는 나노초 단위
- **미실행 테스트** — 종료 코드와 실행 시간은 `null`
- **기준 상태** — `PENDING`, `RUNNING`, `PASSED`, `FAILED`, `UNAVAILABLE`
- **통과 조건** — [실행 상태·출력·종료 코드 비교 방법](content.md#채점-기준) 참고

<br>

## 오류 응답

백엔드가 반환하는 API 오류 본문은 `{ "message": "오류 설명" }` 형식이다.

| 상태 | 원인 |
| --- | --- |
| 400 | 필수값·JSON·UUID·페이지·연도 오류, 지원하지 않는 언어, 잘못된 공개 예제 |
| 401 | 인증 필요 또는 만료·탈퇴한 회원의 인증 |
| 403 | 접근 거부·CSRF 검증 실패 |
| 404 | 없는 실습·콘텐츠 버전·작업·제출 또는 본인 소유가 아닌 제출·채점 작업 |
| 409 | 탈퇴·제출 화면에서 확인한 회원과 현재 로그인 회원이 다름 |
| 500 | 예상하지 못한 서버 처리 오류 |
| 503 | 공용 큐가 가득 찬 경우, 예제 시작 대기 5초 초과 또는 예제 실행 환경 장애·중단 |
