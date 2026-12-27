# API

로컬 기본 주소는 `http://localhost:9090/api`이며, 학습 목록은 `GET http://localhost:9090/api/exercises`로 조회한다.

[엔드포인트](#엔드포인트) · [인증과 변경 요청](#인증과-변경-요청) · [실행·제출 본문](#실행제출-본문) · [오늘의 학습·완료 기록](#오늘의-학습완료-기록) · [콘텐츠·제출 응답](#콘텐츠제출-응답) · [작업 결과](#작업-결과) · [오류 응답](#오류-응답)

<br>

## 엔드포인트

- 표의 경로는 기본 주소 뒤에 추가
- 요청·응답 본문은 JSON 형식이며 `204` 응답에는 본문 없음
- 쿼리 매개변수는 선택으로 표시한 항목 외에 모두 필수

| 기능 | 메서드와 경로 | 접근 | 입력 | 성공 응답 |
| --- | --- | --- | --- | --- |
| 로그인 수단 | `GET /auth/providers` | 공개 | 없음 | 200, 제공자 배열 |
| 현재 회원 | `GET /auth/me` | 로그인 | 없음 | 200, `id`, `name`, `email` |
| CSRF 토큰 | `GET /auth/csrf` | 공개 | 없음 | 200, `headerName`, `token` |
| 로그아웃 | `POST /auth/logout` | 현재 세션 | CSRF 헤더 | 204 |
| 회원 탈퇴 | `DELETE /auth/me` | 로그인 | CSRF 헤더 | 204 |
| 학습 분류 | `GET /exercises/categories` | 공개 | 없음 | 200, 분류 배열 |
| 학습 목록 | `GET /exercises` | 공개 | 없음 | 200, 학습 항목 요약 배열 |
| 학습 상세 | `GET /exercises/{exerciseId}` | 공개 | `language` | 200, 상세 정보 |
| 기준 코드 | `GET /exercises/{exerciseId}/reference` | 공개 | `language`, `contentVersion` | 200, 기준 코드 |
| 오늘의 학습 | `GET /learning/today` | 공개 | 없음 | 200, 배정·본인 상태 |
| 학습 현황·기록 | `GET /learning/history` | 로그인 | `year` (선택) | 200, 현황·연도별 완료 기록 |
| 예제 실행 | `POST /runs` | 공개 | 실행 본문·CSRF 헤더 | 200, `preparation`, `test` |
| 제출 | `POST /submissions` | 로그인 | 제출 본문·CSRF 헤더 | 202, `submissionId`, `jobId` |
| 작업 조회 | `GET /jobs/{jobId}` | 로그인 | 없음 | 200, 본인 채점 결과 |
| 제출 목록 | `GET /submissions` | 로그인 | `exerciseId`, `language`, `page`·`size` (선택) | 200, 본인 제출 페이지 |
| 제출 상세 | `GET /submissions/{submissionId}` | 로그인 | 없음 | 200, 본인 제출·채점 결과 |

### 식별자와 언어

| 항목 | 사용 방법 |
| --- | --- |
| `exerciseId` | 공통 API에서 조회하거나 실행할 실습 선택 |
| `language` | 실습의 `languages` 배열에 있는 `c` 또는 `python` 선택 |
| `jobId` | 작업 조회에 사용하는 UUID |
| `submissionId` | 제출 상세 조회에 사용하는 UUID로 [같은 제출의 작업 ID와 동일](architecture.md#제출-id와-작업-id) |

<br>

## 인증과 변경 요청

### Google 로그인

1. `GET /auth/providers`로 제공자의 `id`, `name`, `authorizationUrl`을 조회한다.
2. 브라우저를 `authorizationUrl`이 가리키는 `/oauth2/authorization/{registrationId}`로 이동한다.
3. `/login/oauth2/code/{registrationId}`에서 콜백을 받으면 성공 시 `/exercises`로, 실패하거나 취소하면 `/login?error=oauth`로 이동한다.

두 OAuth 경로는 사이트 루트에서 시작하므로 앞에 `/api`를 붙이지 않는다.

### 세션과 CSRF

- **인증 유지** — `ALGOSTEADY_SESSION` 쿠키 사용 (`HttpOnly`, `SameSite=Lax`)
- **세션 만료** — 마지막 요청 후 30분 동안 요청이 없으면 만료되며, 같은 계정의 동시 로그인은 세션 한 개로 제한
- **회원 식별** — 인증 세션에서만 회원 ID를 결정하며 본문·쿼리로 다른 회원 지정 불가
- **변경 요청** — POST·DELETE 직전에 `GET /auth/csrf`로 받은 `headerName`을 헤더 이름으로, `token`을 값으로 사용
- **비회원 예제 실행** — `POST /runs`에도 CSRF 헤더 필수

### 작업 조회 권한

| 조회 대상 | 접근 조건 | 응답 |
| --- | --- | --- |
| 전체 채점 (`GRADING`) | 제출한 회원 | 200 |
| 전체 채점 | 비로그인 | 401 |
| 전체 채점 | 다른 회원의 작업 또는 존재하지 않는 ID | 404 |

### 로그아웃과 탈퇴

| 동작 | 처리 결과 |
| --- | --- |
| 로그아웃 | 현재 세션 종료 |
| 회원 탈퇴 | 계정과 본인의 제출 코드·채점 결과·학습 기록 삭제 및 로그인 세션 만료 |
| 탈퇴 후 같은 제공자 계정으로 로그인 | 과거 기록이 없는 새 회원으로 등록 |

<br>

## 실행·제출 본문

아래 필드는 모두 필수이며 빈 문자열이나 공백만 있는 값은 허용하지 않는다.

코드에 NUL 문자(`U+0000`)나 짝이 맞지 않는 UTF-16 서로게이트가 있으면 공용 큐에 넣기 전에 HTTP 400을 반환한다.

C의 문자 리터럴 `'\0'`처럼 역슬래시와 숫자로 작성한 소스는 그대로 실행할 수 있다.

| 공통 필드 | 타입 | 의미 |
| --- | --- | --- |
| `exerciseId` | string | 선택한 실습 ID |
| `contentVersion` | string | 학습 상세에서 받은 `version` |
| `language` | string | 구현 언어 코드 |
| `code` | string | 사용자가 작성한 코드 |

| 요청 | 추가 필드 | 서버 처리 |
| --- | --- | --- |
| 예제 실행 | `exampleId` (string) | 학습 상세의 `publicExamples[].id` 중 선택한 예제 하나 실행 |
| 제출 | 없음 | 요청마다 원본 코드를 담은 새 `GRADING` 작업을 등록하고 전체 테스트 실행 |

테스트 입력·기대값·사용자 함수를 호출하는 코드는 서버가 등록된 콘텐츠에서 선택한다.

<br>

## 오늘의 학습·완료 기록

### 오늘의 학습 조회

`GET /learning/today`는 한국 시간 오전 6시를 기준으로 학습일을 계산하고 DB에 보관한 해당 날짜의 최초 배정을 반환한다.

| 필드 | 의미 |
| --- | --- |
| `learningDate` | 학습 날짜 (`YYYY-MM-DD`) |
| `exerciseId` | 해당 날짜에 배정된 과제 ID |
| `attempted` | 해당 학습일에 배정 과제를 제출한 기록이 있는지 여부 |
| `completed` | 해당 학습일에 배정 과제의 전체 채점을 통과했는지 여부 |

- **비회원** — `attempted`와 `completed` 모두 `false`
- **완료** — `completed`가 `true`이면 우선 표시
- **진행 중** — 제출 기록이 있지만 아직 완료하지 않은 경우에 표시

### 완료 인정 기준

- **기준 시각** — 제출 접수 시각을 사용하므로 [오전 6시 전에 접수한 제출](architecture.md#오늘의-학습)은 채점이 늦게 끝나도 전날로 인정
- **기록 단위** — 회원별·학습일별로 첫 통과 기록만 유지
- **제외 대상** — 예제 실행, 기준 코드 열람, 배정받지 않은 다른 과제 통과

### 연도별 학습 기록 조회

예를 들어 `GET /learning/history?year=2026`은 로그인한 회원의 학습 현황과 2026년에 완료한 날짜를 반환한다.

`year`는 1부터 현재 학습 연도까지 지정할 수 있고, 생략하면 현재 학습 연도를 사용한다.

| 필드 | 의미 |
| --- | --- |
| `learningDate`, `completedToday` | 서버 학습 날짜·오늘 완료 여부 |
| `currentStreak` | 오늘 완료 시 오늘부터, 미완료 시 어제부터 이어지는 연속 완료 일수 |
| `totalCompletedDays` | 선택 연도와 관계없는 오늘까지의 누적 완료 일수 |
| `year` | 조회 연도 |
| `days` | 완료 날짜 `learningDate`와 최초 통과 제출 `submissionId` 배열 |

연도를 바꿔도 연속·누적 일수는 그대로 유지되며 `days`에는 선택한 연도에 완료한 날짜만 포함된다.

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
| 작업 요약 | `jobId`, `status`, `passedCriteria`, `totalCriteria` |
| 제출 상세 | 제출 메타데이터와 `code`, 전체 작업 결과 `job` |

### 콘텐츠 공개 범위

- **목록·상세** — 실습별 최신 등록 버전 사용
- **학습 상세에서 제외** — 기준 코드, 호출 코드, 공개 예제 외의 테스트 케이스
- **제출 후 공개 범위** — 본인의 채점 결과에서 처리된 테스트별 입력, 기대 출력, 실제 출력 확인 가능
- **공개 예제** — `publicExamples`의 각 항목에 `id`, `description`, `input`, `expected` 포함
- **기준 코드** — 요청한 `contentVersion`에 해당하는 코드 반환

### 목록과 페이지 처리

| 항목 | 학습 목록 | 제출 목록 |
| --- | --- | --- |
| 조회 방식 | 서버가 전체 배열 반환 | DB에서 최신순으로 한 페이지 조회 |
| 검색·페이지 처리 | 브라우저에서 분류·이름 검색과 페이지 분할 | 서버에서 과제·언어별로 조회 |
| 기본 페이지 | 화면에서 페이지당 9개 표시 | `page=0`부터 시작하며 기본값은 `size=10` |

제출 목록은 `page`가 음수이거나 `size`가 1~20을 벗어나면 `400`을 반환한다.

조회 결과가 없거나 마지막 페이지를 넘긴 경우에는 `content`가 빈 배열이다.

<br>

## 작업 결과

### 공개 예제 실행 응답

`POST /runs`는 컴파일이나 문법 검사를 거쳐 선택한 예제 하나의 결과를 바로 반환한다.

| 필드 | 의미 |
| --- | --- |
| `preparation` | 컴파일·문법 검사 결과인 `status`, `stdout`, `stderr`, `exitCode`, `message` |
| `test` | 아래 `tests[]`의 한 항목과 같은 형식의 예제 결과와 통과 여부 |

- **성공·오답·컴파일 실패** — HTTP 200으로 응답하며 준비에 실패하면 `test.actual.status`는 `NOT_EXECUTED`
- **저장 범위** — 코드와 결과를 DB에 저장하지 않고 작업 ID도 발급하지 않음
- **화면 복구** — 코드 초안은 브라우저에 유지하고 실행 결과는 새로고침 시 초기화

### 제출 채점 결과

`POST /submissions`는 접수 즉시 식별자를 반환하고, 제출한 회원은 `GET /jobs/{jobId}`로 결과를 조회한다.

대기·채점 중에는 본인 작업의 진행 상황을 서버 메모리에서 조회한다.

제출 목록과 상세에는 채점 종료 후 저장한 결과만 표시하며, 저장 전에 서버가 재시작되면 작업 조회 시 `404`가 반환될 수 있다.

#### 진행 상태와 조회 종료

| 작업 상태 | 의미 |
| --- | --- |
| `QUEUED` | 접수 후 대기 중 |
| `RUNNING` | 컴파일·문법 검사 또는 테스트 진행 중 |
| `COMPLETED` | 처리 완료 (컴파일 실패·오답·시간 초과 포함) |
| `FAILED` | 서버·실행 환경 장애 또는 작업 중단 |

**`COMPLETED`만으로는 정답 여부를 알 수 없다.**

테스트별 통과 여부는 `tests[].passed`, 채점 기준별 결과는 `criteria[].status`에서 확인한다.

브라우저는 대기·실행 중인 작업의 응답을 받은 뒤 500ms 후에 다시 조회한다.

완료·실패·통신 오류·화면 이탈 시 조회를 멈추고, 같은 과제에서 학습 탭과 실습 탭을 오갈 때는 조회를 이어 간다.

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

### 테스트와 채점 기준의 세부 필드

| 항목 | 필드 |
| --- | --- |
| `tests[]` | `testId`, `criterionId`, `description`, `input`, `expected`, `actual`, `passed` |
| `expected` | `stdout`, `exitCode`, `stderrRequired` |
| `actual` | `testId`, `status`, `stdout`, `stderr`, `exitCode`, `executionTimeNanos`, `message` |
| `criteria[]` | `criterionId`, `title`, `description`, `status`, `totalTests`, `completedTests`, `passedTests` |

- **준비 상태** — `SUCCEEDED`, `FAILED`, `TIME_LIMIT_EXCEEDED`, `OUTPUT_LIMIT_EXCEEDED`, `ENVIRONMENT_ERROR`
- **테스트 실행 상태** — `COMPLETED`, `TIME_LIMIT_EXCEEDED`, `OUTPUT_LIMIT_EXCEEDED`, `ENVIRONMENT_ERROR`, `NOT_EXECUTED`
- **실행 시간** — `executionTimeNanos`는 나노초 단위이며 미실행 테스트의 종료 코드와 시간은 `null`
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
| 500 | 예상하지 못한 서버 처리 오류 |
| 503 | 공용 큐가 가득 찬 경우, 예제 시작 대기 5초 초과 또는 예제 실행 환경 장애·중단 |
