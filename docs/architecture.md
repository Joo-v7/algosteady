# AlgoSteady 아키텍처

브라우저에서 **실행**을 누르면 예제 결과가 나올 때까지 요청이 열려 있다.

**제출**을 누르면 서버가 먼저 작업 ID를 돌려주고 브라우저가 그 ID로 채점 진행 상황을 조회한다.

두 요청 모두 [같은 실행 큐](#동시-실행-제한)를 거치지만 DB에 남는 기록은 채점이 끝난 제출뿐이다.

[저장소 구조](#저장소-구조) · [프론트엔드](#프론트엔드) · [백엔드 패키지](#백엔드-패키지) · [실행과 제출](#실행과-제출) · [데이터 모델](#데이터-모델) · [학습 기록](#학습-기록) · [로컬과 서버 구성](#로컬과-서버-구성) · [로그](#로그)

<br>

## 저장소 구조

| 경로 | 역할 | 빌드와 실행 |
| --- | --- | --- |
| [frontend/](../frontend/) | React 화면, Monaco 편집기, API 호출 | 로컬에서는 Vite로 실행하고 운영 환경에서는 프론트엔드 컨테이너의 Nginx가 `dist/` 제공 |
| [backend/](../backend/) | Java 21 기반 Spring Boot API와 채점 엔진 | Maven으로 실행 JAR 생성 |
| [content/](../content/) | 과제 설명, 시각화 단계, 언어별 코드와 테스트 | Maven이 JAR에 포함하고 서버 시작 시 검증 후 DB에 등록 |
| [runners/](../runners/) | 언어별 실행 이미지의 Dockerfile | 코드 실행을 담당하는 Docker 데몬에서 언어별 이미지 사전 빌드 |
| [compose.yaml](../compose.yaml) | 로컬 개발용 DB | 개발 환경에서 PostgreSQL만 실행 |
| [deploy/](../deploy/) | 서버용 Compose, 서비스별 Dockerfile, Nginx 설정, 배포 스크립트 | GHCR에서 두 이미지를 받아 프론트엔드와 백엔드 교체 |
| [CI/CD](../.github/workflows/ci-cd.yml) | 자동 검증과 수동 배포 | 백엔드와 프론트엔드를 병렬로 검증하고 배포를 요청한 경우에만 서버에 반영 |
| [docs/](./) | 설계와 검증 기준 | [학습 목록](curriculum.md) · [API 명세](api.md) · [과제 작성 규칙](content.md) · [테스트](testing.md) |

과제 파일은 Maven 빌드 시 JAR에 포함된다.

서버가 시작될 때 이미 등록한 버전의 내용이 달라졌다면 [콘텐츠 등록 단계](content.md#기존-db와-내용이-다를-때)에서 시작을 중단한다.

<br>

## 프론트엔드

- [main.tsx](../frontend/src/main.tsx) — React 앱과 라우터 초기화
- [App.tsx](../frontend/src/App.tsx) — 로그인 상태와 URL에 따라 페이지 표시
- **기본 경로** — `/` 접속 시 `/exercises`로 이동

| 위치 | 책임 |
| --- | --- |
| [pages/catalog](../frontend/src/pages/catalog/) | 오늘의 학습, 분류 필터, 과제명 검색, URL 기반 페이지네이션 |
| [pages/exercise](../frontend/src/pages/exercise/) | 단계별 시각화, 언어 전환, 초안 관리, 예제 실행과 제출 상태 조회 |
| [pages/submission](../frontend/src/pages/submission/) | 과제별·날짜별 제출 조회, 언어 필터, 제출 당시 코드와 기준별 결과 표시 |
| [마이페이지](../frontend/src/pages/MyPage.tsx) · [학습 달력](../frontend/src/pages/LearningCalendar.tsx) | 학습 현황, 날짜 선택과 해당 학습일의 제출 기록 표시 |
| [auth](../frontend/src/auth/) | 탭 간 로그인 상태 재확인과 회원 전용 화면 접근 제어 |
| [api](../frontend/src/api/) | 요청·응답 타입과 API 호출, 변경 요청의 CSRF 토큰 처리 |
| [components](../frontend/src/components/) · [presentation](../frontend/src/presentation/) | 헤더·푸터·페이지네이션·제출 표·결과 패널과 언어·날짜·상태 표시 규칙 |
| [styles](../frontend/src/styles/) | 공통 CSS 변수, 페이지별 스타일, 자료구조와 알고리즘 시각화 스타일 |

<br>

### 학습과 실습 전환

[ExerciseWorkspace](../frontend/src/pages/exercise/ExerciseWorkspace.tsx)가 두 탭의 코드와 채점 상태를 함께 관리한다.

[코드 편집기](../frontend/src/pages/exercise/CodeEditor.tsx)는 실습 탭을 처음 열 때 불러온다.

학습 탭으로 돌아가도 작성 중인 코드와 채점 진행 상황은 그대로 유지된다.

언어를 바꾸면 해당 언어의 초안과 마지막 제출 결과를 불러온다.

새 과제 데이터를 가져오지 못하면 이전 언어의 화면을 유지한다.

<br>

### 브라우저에 남는 데이터

| 데이터 | 저장 기준 | 다시 열었을 때 |
| --- | --- | --- |
| 코드 초안 | 브라우저 프로필, 과제, 버전, 언어 | 로그아웃하거나 계정을 바꿔도 유지 |
| 마지막 채점 작업 ID | 초안과 같은 기준에 회원 ID 추가 | 해당 회원의 마지막 채점 결과 조회 |
| 공개 예제 실행 결과 | 현재 화면 | 새로고침하면 초기화 |
| 달력에서 선택한 날짜 | 현재 화면과 연도 | 화면을 벗어나거나 연도를 바꾸면 초기화 |

학습 내용과 기준 코드는 로그인 없이 볼 수 있다.

학습 목록은 브라우저에서 분류와 이름으로 검색하고 한 페이지에 9개씩 표시한다.

<br>

## 백엔드 패키지

[com.algosteady](../backend/src/main/java/com/algosteady/) 아래에 기능별 패키지를 두고, 각 기능 안에서 요청 처리와 데이터 접근을 나눈다.

- **Controller** — HTTP 요청 수신과 응답 반환
- **Service** — 비즈니스 로직과 트랜잭션 관리
- **Repository** — DB 조회와 저장

| 패키지 | 책임 |
| --- | --- |
| `exercise` | 콘텐츠 검증·버전별 등록, 분류·목록·상세·기준 코드 조회 |
| `submission` | 로그인한 회원의 제출 접수, 본인 제출 목록과 상세 조회 |
| `judging` | 예제 실행, 제출 채점, 진행 상태 관리, 결과 저장·집계 |
| `judging.runner` | 공용 큐와 스레드 풀 관리, Docker 컨테이너 생성·정리, 코드 실행과 출력 수집 |
| `learning` | 오늘의 학습 배정, 완료 기록, 학습 현황과 연간 달력 조회 |
| `auth` | Google OAuth 로그인, 세션·CSRF, 현재 회원 조회·로그아웃·탈퇴 API |
| `member` | 회원 등록, 프로필 갱신, 계정 삭제 |
| `common` | 공통 오류 응답과 연결 종료 처리 |

<br>

### 제출 ID와 작업 ID

`submissionId`와 `jobId`는 같은 UUID다.

1. [SubmissionService](../backend/src/main/java/com/algosteady/submission/service/SubmissionService.java)가 회원과 콘텐츠를 확인하고 접수일의 과제를 배정한다.
2. 채점 중에는 작업 ID로 메모리에서 진행 상황을 조회한다.
3. [GradingStore](../backend/src/main/java/com/algosteady/judging/service/GradingStore.java)가 제출 원본과 테스트별 결과를 한 트랜잭션에 저장한다.
4. 저장 후에는 같은 ID로 `submission`에서 제출을 조회한다.

<br>

## 실행과 제출

예제는 `POST /api/runs`로 요청하고 제출은 `POST /api/submissions`로 접수한다.

[API 명세](api.md#실행제출-본문)에서 요청 예시와 응답 형식을 확인할 수 있다.

```mermaid
sequenceDiagram
    participant UI as React
    participant API as Spring Boot
    participant Pool as Thread Pool
    participant Worker as ExecutionWorker
    participant Docker
    participant DB as PostgreSQL
    UI->>API: 예제 실행 또는 제출
    alt 예제 실행
        API->>Pool: 예제 실행 요청
        Pool->>Docker: 선택한 공개 예제 실행
        Docker-->>Pool: 예제 결과
        Pool-->>API: 준비와 실행 결과
        API-->>UI: 200 예제 결과
    else 제출
        API->>Worker: 채점 요청
        Worker->>Pool: 대기 상태 등록 후 작업 전달
        API-->>UI: 202 제출 ID와 작업 ID
        Pool->>Worker: 채점 시작
        Worker->>Docker: 전체 테스트 실행
        loop 채점 중
            UI->>API: 작업 ID로 진행 상황 조회
            API->>Worker: 본인 작업의 진행 상태 확인
            Worker-->>API: 메모리에 보관한 상태와 테스트 결과
            API-->>UI: 대기 또는 채점 중
        end
        Docker-->>Worker: 채점 종료
        Worker->>DB: GradingStore를 통해 제출 코드와 결과 저장
        UI->>API: 같은 작업 ID로 결과 조회
        API->>DB: 본인 제출 조회
        API-->>UI: 최종 결과
    end
```

<br>

### 동시 실행 제한

[ExecutionPool](../backend/src/main/java/com/algosteady/judging/runner/service/ExecutionPool.java)의 작업 스레드 하나가 한 번에 컨테이너 하나를 실행한다.

`ThreadPoolExecutor`의 작업 스레드가 모두 바쁘면 새 요청은 `ArrayBlockingQueue`에 들어온 순서대로 기다린다.

| `algosteady.runner` 설정 | 기본값 | 적용 범위 |
| --- | --- | --- |
| `worker-count` | 2 | 백엔드 한 대의 작업 스레드 수 |
| `queue-capacity` | 20 | 최대 대기 건수 (포화 시 추가 요청에 HTTP 503 반환) |
| `execution-wait-timeout` | 5s | 예제 실행 전 최대 대기 시간 (초과 시 실행을 취소하고 HTTP 503 반환) |

예제의 5초 제한은 실행을 시작하기 전까지 기다리는 시간이다.

이미 실행 중인 예제와 제출 대기에는 이 제한을 적용하지 않는다.

| [실행 설정](../backend/src/main/resources/application.properties) | 기본값 |
| --- | --- |
| 컴파일 또는 문법 검사 | 30초 |
| 테스트 한 건 | 2초 |
| 컨테이너 한 개 | CPU 1개 분량, 메모리 512 MiB, 프로세스 128개 |
| 출력 제한 | 1 MiB |

<br>

### 작업 진행과 복구

**현재 구성은 백엔드 한 대를 전제로 한다.**

제출을 접수한 백엔드의 메모리에 진행 상황이 남기 때문에 다른 인스턴스에서는 저장 전 작업을 조회할 수 없다.

| 상황 | 처리 방식 |
| --- | --- |
| 대기·채점 중 | 응답을 받고 500ms 뒤에 다시 조회 |
| 완료·실패·통신 오류·화면 이탈 | 조회 중단 |
| 페이지 새로고침 | 회원별 마지막 작업 ID로 상태 조회 |
| 재제출 접수 실패 | 직전 결과와 작업 ID를 유지하고 오류 표시 |
| 저장 전 백엔드 재시작 | 작업이 유실되면 해당 ID 조회 시 404 반환 |

<br>

### 코드 실행 환경

콘텐츠 조회와 결과 저장을 별도 트랜잭션으로 처리해 Docker 실행 중에는 DB 연결을 점유하지 않는다.

1. [RunService](../backend/src/main/java/com/algosteady/judging/service/RunService.java) 또는 [ExecutionWorker](../backend/src/main/java/com/algosteady/judging/service/ExecutionWorker.java)가 접수 당시 콘텐츠 버전에서 테스트 입력을 선택한다.
2. [Docker Runner](../backend/src/main/java/com/algosteady/judging/runner/)가 작업당 컨테이너 하나를 만들고 입력 폴더를 `/input`에 읽기 전용으로 연결한다.
3. [LanguageSpec](../backend/src/main/java/com/algosteady/judging/runner/language/LanguageSpec.java)에 따라 언어별로 컴파일이나 문법 검사를 수행한다.
4. 준비가 끝나면 같은 컨테이너에서 테스트마다 새 프로세스를 시작한다.
5. 예제와 제출에 [같은 판정 기준](content.md#채점-기준)을 적용하고 채점 진행 상황을 메모리에 반영한다.
6. 작업이 끝나거나 오류가 발생하면 컨테이너와 임시 폴더를 정리한다.

[DockerExecutionSession](../backend/src/main/java/com/algosteady/judging/runner/infrastructure/DockerExecutionSession.java)이 실행 컨테이너의 네트워크를 차단하고 Docker에 자원 제한을 요청한다.

서버에서는 [채점 컨테이너에 실제로 적용된 한도](../deploy/README.md#채점-환경)를 확인한다.

<br>

## 데이터 모델

![회원, 제출, 콘텐츠, 일일 학습의 주요 키와 관계](diagrams/erd.svg)

ERD에는 DB에 정의된 외래 키 관계만 표시했다.

애플리케이션은 콘텐츠의 분류 코드로 학습 목록의 분류를 찾고, 과제 ID로 그날의 학습 과제를 조회한다.

[초기 스키마](../backend/src/main/resources/db/migration/V1__init.sql)는 회원, 학습 콘텐츠, 제출, 일일 학습을 여덟 테이블로 관리한다.

| 테이블 | 한 행의 의미 | 중복 방지와 참조 관계 |
| --- | --- | --- |
| `member_account` | 로그인한 회원 한 명 | OAuth 제공자와 제공자 계정 식별자 조합이 유일 |
| `exercise_category` | 목록에 표시하는 학습 분류 | 분류 ID와 표시 순서가 각각 유일 |
| `exercise_category_mapping` | 콘텐츠 분류와 목록 분류의 연결 | 콘텐츠 분류 하나가 목록 분류 하나를 참조 |
| `exercise_content` | 한 과제의 특정 버전 | 과제 ID와 버전 조합이 유일하며 설명·코드·테스트를 JSONB에 보관 |
| `submission` | 채점이 끝난 제출 한 건 | 회원과 접수 당시의 콘텐츠 버전을 참조 |
| `submission_test_result` | 한 제출의 테스트 한 건 | 제출 ID와 테스트 ID 조합이 유일 |
| `daily_learning` | 해당 학습일의 공통 과제 | 학습일이 기본 키이며 과제 ID만 저장 |
| `daily_learning_completion` | 회원이 그날의 지정 과제를 처음 통과한 제출 | 회원과 학습일 조합이 유일하며 통과한 제출을 참조 |

- **메모리에서 관리하는 상태** — `QUEUED`, `RUNNING`
- **`submission.status`에 저장하는 상태** — `COMPLETED`, `FAILED`

<br>

### 제출 목록 조회

[제출 목록 API](api.md#제출-목록-조회)는 로그인한 회원의 기록만 조회한다.

- **과제별** — 과제 ID로 조회하고 필요하면 언어로 필터링
- **날짜별** — 학습일의 시작부터 다음 학습일 직전까지 접수한 모든 제출
- **정렬** — 접수 시각과 제출 ID의 내림차순

목록에서는 현재 페이지의 테스트 ID와 통과 여부만 한 번에 조회한다.

실제 출력은 제출 상세를 열 때 읽는다.

<br>

## 학습 기록

### 회원과 세션

| 시점 | 처리 방식 |
| --- | --- |
| 로그인 | Google OAuth 제공자 ID와 제공자의 사용자 ID 조합으로 회원을 찾고 서버 세션으로 인증 유지 |
| 재로그인 | [세션 저장소](../backend/src/main/java/com/algosteady/auth/security/MemberSessionRegistry.java)가 내부 회원 ID로 이전 세션을 찾아 만료 처리 |
| 로그아웃 | 현재 세션 종료 |
| 회원 탈퇴 | 회원과 본인 제출·채점·학습 기록을 삭제하고 등록된 로그인 세션 만료 |

브라우저 탭으로 돌아오거나 다른 탭에서 로그인 상태가 바뀌면 서버에 현재 회원 정보를 다시 요청한다.

제출과 탈퇴 요청에는 [회원 확인 헤더](api.md#회원-확인-헤더)를 보낸다.

탈퇴와 채점 결과 저장이 겹치면 회원 행을 잠가 처리 순서를 조율한다.

<br>

### 오늘의 학습

학습일은 한국 시간 오전 6시에 시작한다.

[DailyLearning](../backend/src/main/java/com/algosteady/learning/domain/DailyLearning.java)은 날짜와 정렬된 과제 ID 목록으로 그날의 과제를 고른다.

그날의 첫 배정을 `daily_learning`에 저장하므로 도중에 새 과제가 등록돼도 배정은 유지된다.

**오전 5시 59분에 제출하고 6시 1분에 통과하면 전날 기록에 남는다.**

어느 날의 과제인지는 서버가 제출을 접수한 시각에 결정한다.

1. 모든 채점 기준을 통과하면 `judging`이 `GradingPassedEvent`를 발행한다.
2. `learning`이 제출한 과제와 접수일의 지정 과제를 대조한다.
3. 지정 과제의 첫 정답이면 제출과 함께 `daily_learning_completion`에 완료 기록을 저장한다.

이후 제출이 실패해도 오늘의 학습은 완료 상태로 남는다.

<br>

### 학습 현황과 달력

오늘의 학습 완료 여부는 `daily_learning_completion`에서 읽는다.

연속·누적 학습 일수는 `submission`에서 회원이 해결한 모든 과제를 학습일별로 묶어 계산한다.

예를 들어 월요일부터 이틀 연속 한 문제씩 해결했다면 수요일 오전 6시에도 연속 학습은 2일이다.

수요일에 오답만 제출하면 달력에는 노란색으로 표시되고, 목요일 오전 6시가 되면 연속 기록은 끊긴다.

| 집계 항목 | 기준 |
| --- | --- |
| 해결한 문제 수 | 제출 당시의 모든 테스트를 통과한 과제 ID 수 |
| 학습 일수 | 한 문제 이상 해결한 날짜 수 |
| 달력의 초록색 날짜 | 정답이 하나 이상 있는 날 |
| 달력의 노란색 날짜 | 제출했지만 정답이 없는 날 |

달력에서 날짜를 선택하면 [날짜별 제출 목록](api.md#제출-목록-조회)을 불러오고 각 제출 ID로 상세 결과를 조회한다.

<br>

## 로컬과 서버 구성

| 항목 | 로컬 개발 | 서버 배포 |
| --- | --- | --- |
| Spring 프로필 | `dev` | `prod` |
| 웹 화면 | Vite가 `localhost:5173`에서 제공 | 프론트엔드 이미지에 포함된 Nginx가 React 빌드 파일 제공 |
| 백엔드 | 호스트에서 Java 21로 실행 | 백엔드 컨테이너에서 `app.jar` 실행 |
| DB 연결 | `localhost:5432` | Compose 내부 서비스 주소 `postgres:5432` |
| 코드 실행 | 로컬 Docker 데몬 | `algosteady` 계정의 전용 Rootless Docker 데몬 |

Vite와 Nginx는 모두 `/api`, `/oauth2`, `/login/oauth2` 요청을 백엔드로 전달한다.

<br>

### 서버의 요청 경로

![Nginx, Spring Boot, PostgreSQL과 Docker의 연결 구조](diagrams/architecture.svg)

1. [호스트 Nginx](../deploy/nginx.conf)가 HTTPS 연결을 처리하고 AlgoSteady 도메인의 요청을 `127.0.0.1:18080`으로 보낸다.
2. [프론트엔드 Nginx](../deploy/frontend/nginx.conf)가 React 화면을 제공하고 API와 OAuth 요청은 `backend:9090`으로 보낸다.
3. 백엔드는 `postgres:5432`에 연결하고 코드 실행에 필요한 임시 컨테이너를 전용 Rootless Docker 데몬에 요청한다.

[서버용 Compose](../deploy/compose.yaml)는 PostgreSQL이 연결을 받을 준비가 된 뒤 백엔드를 시작한다.

호스트에 연결한 포트는 프론트엔드의 `127.0.0.1:18080 → 8080` 하나다.

백엔드는 프론트엔드와 `web` 네트워크를, PostgreSQL과 `default` 네트워크를 공유한다.

<br>

### 호스트와 컨테이너의 연결

| 자원 | 공유 방식 | 이유와 제약 |
| --- | --- | --- |
| Docker 소켓 | [백엔드 이미지](../deploy/backend/Dockerfile)의 Docker CLI가 `/var/run/docker.sock`을 통해 호스트의 전용 데몬에 명령 전달 | 데몬 전체를 제어할 수 있어 백엔드에만 연결 |
| 작업 폴더 | 호스트와 백엔드에 `RUNNER_WORKSPACE`를 같은 절대 경로로 연결하고 JVM 임시 폴더로 사용 | 호스트 데몬이 백엔드에서 만든 소스 파일을 같은 경로에서 읽어야 함 |
| 정적 파일 | [프론트엔드 이미지](../deploy/frontend/Dockerfile)에 React 빌드 결과물과 내부 Nginx 설정 포함 | 호스트의 정적 파일 경로에 의존하지 않음 |

[재배포](../deploy/README.md#재배포)할 때는 PostgreSQL을 유지한 채 프론트엔드와 백엔드를 교체하므로 서비스가 잠시 중단될 수 있다.

<br>

### 환경별 설정

[공통 설정](../backend/src/main/resources/application.properties)에 활성 프로필의 설정을 추가로 적용한다.

| 프로필 | DB와 프론트엔드 주소 |
| --- | --- |
| [개발](../backend/src/main/resources/application-dev.properties) | 로컬 PostgreSQL에 연결하며 `FRONTEND_URL` 기본값은 `http://localhost:5173` |
| [운영](../backend/src/main/resources/application-prod.properties) | 공통 DB·OAuth 환경변수 외에 `POSTGRES_HOST`와 `FRONTEND_URL` 필수, `POSTGRES_PORT` 기본값은 `5432` |

서버가 시작되면 [Flyway 마이그레이션](../backend/src/main/resources/db/migration/)으로 스키마 변경을 적용하고 JPA가 매핑을 검증한다.

운영 DB에 적용한 SQL은 유지하고, 이후 변경은 다음 번호의 마이그레이션으로 추가한다.

<br>

## 로그

[Logback](../backend/src/main/resources/logback-spring.xml)은 개발 환경에서는 콘솔에, 운영 환경에서는 콘솔과 파일에 로그를 남긴다.

**운영 서버의 로그 경로 (배포 디렉터리 기준)**

- 일반 로그 — `logs/backend/application.log`
- 오류 로그 — `logs/backend/error.log`

| 환경변수 | 용도 | 애플리케이션 기본값 | 서버용 Compose 적용값 |
| --- | --- | --- | --- |
| `LOGGING_FILE_PATH` | 로그 저장 경로 | `logs` | `/app/logs` |
| `ALGOSTEADY_INSTANCE_NAME` | 실행 인스턴스 이름 | `default` | `backend` |
| `ALGOSTEADY_RELEASE_VERSION` | 로그에 표시할 배포 버전 | `local` | 배포한 커밋의 SHA |
