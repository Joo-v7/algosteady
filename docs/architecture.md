# AlgoSteady 아키텍처

공개 예제를 실행하면 서버가 Docker 컨테이너에서 코드를 실행한 뒤 HTTP 응답으로 결과를 바로 돌려준다.

예제 실행과 제출은 같은 큐와 스레드 풀을 사용하며, PostgreSQL에는 채점이 끝난 제출만 저장한다.

[저장소 구조](#저장소-구조) · [프론트엔드](#프론트엔드) · [백엔드 패키지](#백엔드-패키지) · [실행과 제출](#실행과-제출) · [데이터 모델](#데이터-모델) · [학습 기록](#학습-기록) · [로컬과 서버 구성](#로컬과-서버-구성) · [로그](#로그)

<br>

## 저장소 구조

| 경로 | 역할 | 빌드와 실행 |
| --- | --- | --- |
| [frontend/](../frontend/) | React 화면, Monaco 편집기, API 호출 | 로컬에서는 Vite로 실행하고 서버에서는 Nginx가 `dist/` 제공 |
| [backend/](../backend/) | Java 21 기반 Spring Boot API와 채점 엔진 | Maven으로 실행 JAR 생성 |
| [content/](../content/) | 과제 설명, 시각화 단계, 언어별 코드와 테스트 | Maven이 JAR에 포함하고 서버 시작 시 검증 후 DB에 등록 |
| [runners/](../runners/) | C17과 Python 3.14 실행 이미지의 Dockerfile | 코드 실행을 담당하는 Docker 데몬에서 언어별 이미지 사전 빌드 |
| [compose.yaml](../compose.yaml) | 로컬 개발용 DB | 개발 환경에서 PostgreSQL만 실행 |
| [deploy/](../deploy/) | 서버용 Compose, 백엔드 Dockerfile, Nginx 설정, 환경변수 양식 | 서버에서 백엔드와 DB를 실행하고 호스트 Nginx에 사이트 등록 |
| [CI](../.github/workflows/ci.yml) | 브랜치와 이벤트에 따른 자동 검증 | 백엔드 테스트와 프론트엔드 검증·빌드를 병렬 실행 |
| [docs/](./) | 설계와 데이터 형식 | [학습 목록](curriculum.md) · [API 명세](api.md) · [콘텐츠 작성 규격](content.md) |

### 언어별 콘텐츠 구성

[고정 배열 스택](../content/stack-array/)은 `exercise.json`에 공통 설명과 시각화 단계를 두고 `c/`와 `python/`에 시작 코드, 기준 코드, 호출 코드와 테스트를 나눠 둔다.

제출 당시의 채점 기준을 보존하기 위해 이미 등록된 버전의 내용이 달라지면 서버 시작을 중단한다.

과제 내용을 수정할 때는 [버전 관리 기준](content.md#등록버전-관리)에 따라 버전을 올리고 JAR를 다시 빌드한다.

<br>

## 프론트엔드

[main.tsx](../frontend/src/main.tsx)에서 React 앱과 라우터를 초기화하고, [App.tsx](../frontend/src/App.tsx)에서 로그인 상태와 URL에 따라 페이지를 표시한다.

홈 주소인 `/`로 접속하면 `/exercises`로 이동한다.

| 위치 | 책임 |
| --- | --- |
| [pages/catalog](../frontend/src/pages/catalog/) | 오늘의 학습, 분류 필터, 과제명 검색, URL 기반 페이지네이션 |
| [pages/exercise](../frontend/src/pages/exercise/) | 단계별 시각화, 언어 전환, 초안 관리, 예제 실행과 제출 상태 조회 |
| [pages/submission](../frontend/src/pages/submission/) | 본인의 과제·언어별 제출 목록과 제출 당시 코드·결과 표시 |
| [auth](../frontend/src/auth/) | 로그인 상태를 확인한 뒤 회원 전용 화면으로 연결 |
| [api](../frontend/src/api/) | 요청·응답 타입과 API 호출, 변경 요청의 CSRF 토큰 처리 |
| [components](../frontend/src/components/) · [presentation](../frontend/src/presentation/) | 헤더·페이지네이션·결과 패널과 날짜·상태 표시 규칙 |
| [styles](../frontend/src/styles/) | 공통 CSS 변수, 페이지별 스타일, 자료구조와 알고리즘 시각화 스타일 |

[ExerciseWorkspace](../frontend/src/pages/exercise/ExerciseWorkspace.tsx)에서 두 탭의 상태를 함께 관리하므로 학습과 실습을 오갈 때도 작성 중인 코드와 진행 중인 채점이 유지된다.

[코드 편집기](../frontend/src/pages/exercise/CodeEditor.tsx)는 실습 탭을 처음 열 때 불러온다.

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

### 제출 ID와 작업 ID

접수 시 발급한 UUID로 처리 중에는 메모리에서 진행 상황을 조회하고, 저장 후에는 `submission`에서 같은 제출을 찾는다.

[SubmissionService](../backend/src/main/java/com/algosteady/submission/service/SubmissionService.java)는 회원과 콘텐츠를 확인하고 접수 시각에 해당하는 학습일의 과제를 배정한다.

[GradingStore](../backend/src/main/java/com/algosteady/judging/service/GradingStore.java)는 채점 종료 후 제출 원본과 `submission_test_result`의 테스트별 결과를 한 트랜잭션에 저장한다.

오늘의 학습을 통과하면 `daily_learning_completion.submission_id`도 이 트랜잭션에서 연결한다.

<br>

## 실행과 제출

![예제 실행과 제출이 공용 큐와 스레드 풀을 거쳐 처리되는 과정](diagrams/judging.svg)

| 동작 | 접근 | 실행 범위 | 응답 | DB 저장 |
| --- | --- | --- | --- | --- |
| `POST /api/runs` | 비회원도 가능 | 선택한 공개 예제 하나 | 200, 준비·실행 결과 | 없음 |
| `POST /api/submissions` | 로그인 필요 | 해당 언어의 전체 테스트 | 202, 제출 ID와 작업 ID | 채점 종료 후 원본 코드·최종 상태·결과 |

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

### 동시 실행 제한

[ExecutionPool](../backend/src/main/java/com/algosteady/judging/runner/service/ExecutionPool.java)은 `ThreadPoolExecutor`로 고정 크기의 스레드 풀을 구성하고, 대기 중인 요청은 `ArrayBlockingQueue`에 들어온 순서대로 처리한다.

각 worker thread는 한 번에 컨테이너 하나를 실행한다.

기본 설정에서는 요청 종류와 관계없이 최대 두 건을 동시에 처리할 수 있다.

| `algosteady.runner` 설정 | 기본값 | 적용 범위 |
| --- | --- | --- |
| `worker-count` | 2 | 백엔드 인스턴스당 worker thread 수 |
| `queue-capacity` | 20 | 최대 대기 건수 (포화 시 추가 요청에 HTTP 503 반환) |
| `execution-wait-timeout` | 5s | 예제 실행 전 최대 대기 시간 (초과 시 실행을 취소하고 HTTP 503 반환) |

제출에는 예제 대기 제한을 적용하지 않으며 컴파일과 테스트에는 별도 시간 제한을 적용한다.

### 작업 진행과 복구

브라우저는 제출 접수 시 받은 `jobId`로 채점 진행 상황을 조회한다.

| 시점 | 처리 방식 |
| --- | --- |
| 대기·실행 중 | 브라우저가 500ms 후 상태를 다시 조회 |
| 페이지 새로고침 | 브라우저에 남은 초안과 회원별 마지막 작업 ID로 제출 상태를 복구하고 예제 결과는 초기화 |
| 제출 목록·상세 조회 | 채점 종료 후 저장한 본인 기록만 조회 |
| 백엔드 재시작 | 저장 전 작업은 유실될 수 있으며 해당 ID 조회 시 404 반환 |

진행 상황은 요청을 접수한 백엔드의 메모리에 있으므로 현재 구성은 백엔드 한 대를 전제로 한다.

### 코드 실행 환경

콘텐츠 조회와 결과 저장을 별도 트랜잭션으로 처리해 Docker 실행 중에는 DB 연결을 점유하지 않는다.

1. [RunService](../backend/src/main/java/com/algosteady/judging/service/RunService.java) 또는 [ExecutionWorker](../backend/src/main/java/com/algosteady/judging/service/ExecutionWorker.java)가 접수 당시 콘텐츠 버전에서 테스트 입력을 선택한다.
2. [Docker Runner](../backend/src/main/java/com/algosteady/judging/runner/)가 작업당 컨테이너 하나를 만들고 입력 폴더를 `/input`에 읽기 전용으로 연결한다.
3. [LanguageSpec](../backend/src/main/java/com/algosteady/judging/runner/language/LanguageSpec.java)에 따라 C는 GCC로 컴파일하고 Python은 문법을 검사한다.
4. 준비가 끝나면 같은 컨테이너에서 테스트마다 새 프로세스를 시작한다.
5. 예제와 제출에 [같은 판정 기준](content.md#채점-기준)을 적용하고 채점 진행 상황을 메모리에 반영한다.
6. 작업이 끝나거나 오류가 발생하면 컨테이너와 임시 폴더를 정리한다.

**실행 제한**

- [실행 설정](../backend/src/main/resources/application.properties)에서 이미지 이름과 시간·CPU·메모리·프로세스 수·출력량 한도 지정
- [DockerExecutionSession](../backend/src/main/java/com/algosteady/judging/runner/infrastructure/DockerExecutionSession.java)에서 네트워크를 차단하고 Docker에 자원 제한 요청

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
| `daily_learning_completion` | 회원이 그날 처음 통과한 제출 | 회원과 학습일 조합이 유일하며 통과한 제출을 참조 |

`QUEUED`와 `RUNNING`은 메모리에만 존재하고 `submission.status`에는 `COMPLETED`와 `FAILED`만 들어간다.

제출 목록은 회원·과제·언어를 조건으로 접수 시각과 ID의 내림차순으로 정렬하며, `submission_member_history` 인덱스도 이 순서를 따른다.

목록에서는 현재 페이지에 해당하는 테스트 ID와 통과 여부를 한 번에 조회하고, 실제 출력은 상세 조회에서 읽는다.

<br>

## 학습 기록

### 인증과 데이터 저장

| 기능 | 처리 위치와 동작 |
| --- | --- |
| 코드 초안 | 같은 브라우저 프로필에서 과제·콘텐츠 버전·언어별로 공유하며 로그아웃 후에도 유지 |
| 학습 목록 | 브라우저에서 분류·이름으로 검색하고 페이지당 9개씩 표시 |
| 학습 내용과 기준 코드 | 로그인 없이 조회 가능 |
| 로그인 | Google OAuth 제공자 ID와 제공자의 사용자 ID 조합으로 회원을 찾고 서버 세션으로 인증 유지 |
| 재로그인 | [세션 저장소](../backend/src/main/java/com/algosteady/auth/security/MemberSessionRegistry.java)가 내부 회원 ID로 이전 세션을 찾아 만료 처리 |
| 로그아웃 | 현재 세션 종료 |
| 회원 탈퇴 | 회원과 본인 제출·채점·학습 기록을 삭제하고 등록된 로그인 세션 만료 |

탈퇴 처리와 제출·채점 결과 저장이 겹칠 때는 회원 레코드에 잠금을 걸어 처리 순서를 조율한다.

### 오늘의 학습

학습일은 한국 시간 오전 6시에 바뀌며, 날짜와 등록된 과제 ID로 모든 회원에게 공통인 과제를 골라 그날의 첫 배정을 DB에 보관한다.

**완료 날짜는 제출을 접수한 시각으로 결정한다.**

| 예시 시각 | 처리 결과 |
| --- | --- |
| 오전 5시 59분 | 전날에 배정된 과제의 제출 접수 |
| 오전 6시 | 새 학습일 시작 |
| 오전 6시 1분 | 앞서 접수한 제출이 처음으로 전체 채점을 통과하면 전날의 학습 완료로 기록 |

모든 채점 기준을 통과하면 `judging`이 `GradingPassedEvent`를 발행한다.

`learning`은 제출을 접수한 학습일의 배정 과제인지 확인하고, 첫 통과라면 제출을 저장하는 트랜잭션에서 완료 기록도 저장한다.

- 이후 제출이 실패해도 최초 완료 기록 유지
- 마이페이지에서 연속·누적 완료 일수와 연간 달력 표시
- 완료 날짜를 선택하면 처음 통과한 제출의 상세 화면으로 이동

<br>

## 로컬과 서버 구성

| 항목 | 로컬 개발 | 서버 배포 |
| --- | --- | --- |
| Spring 프로필 | `dev` | `prod` |
| 웹 화면 | Vite가 `localhost:5173`에서 제공 | 호스트 Nginx가 `/var/www/algosteady/`의 React 빌드 파일 제공 |
| 백엔드 | 호스트에서 Java 21로 실행 | 백엔드 컨테이너에서 `app.jar` 실행 |
| DB 연결 | `localhost:5432` | Compose 내부 서비스 주소 `postgres:5432` |
| 코드 실행 | 로컬 Docker 데몬 | `algosteady` 계정의 전용 Rootless Docker 데몬 |

Vite와 Nginx는 모두 `/api`, `/oauth2`, `/login/oauth2` 요청을 백엔드로 전달한다.

**[로컬 실행](development.md#로컬-실행) 준비**

- 터미널이나 IntelliJ 실행 구성에 DB·OAuth 환경변수와 활성 프로필 지정
- Windows에서는 Docker Runner에 필요한 POSIX 파일 권한을 사용할 수 있도록 WSL2 등 Linux 환경에서 실행

### 서버의 요청 경로

![Nginx, Spring Boot, PostgreSQL과 Docker의 연결 구조](diagrams/architecture.svg)

Nginx는 API와 OAuth 요청을 `127.0.0.1:9090`으로 전달하고, 백엔드는 전용 Rootless Docker 데몬에 작업별 실행 컨테이너 생성을 요청한다.

[서버용 Compose](../deploy/compose.yaml)는 PostgreSQL이 연결을 받을 준비가 된 뒤 백엔드를 시작한다.

백엔드 포트는 호스트의 루프백 주소에만 열고 PostgreSQL에는 Compose 내부 네트워크로 연결한다.

### 호스트와 컨테이너의 연결

| 자원 | 공유 방식 | 이유와 제약 |
| --- | --- | --- |
| Docker 소켓 | [백엔드 이미지](../deploy/Dockerfile)의 Docker CLI가 `/var/run/docker.sock`을 통해 호스트의 전용 데몬에 명령 전달 | 데몬 전체를 제어할 수 있어 백엔드에만 연결 |
| 작업 폴더 | 호스트와 백엔드에 `RUNNER_WORKSPACE`를 같은 절대 경로로 연결하고 JVM 임시 폴더로 사용 | 호스트 데몬이 백엔드에서 만든 소스 파일을 같은 경로에서 읽어야 함 |
| 정적 파일 | 호스트에 [Nginx 사이트 설정](../deploy/nginx.conf)을 등록하고 React 빌드 결과물을 정적 파일 경로로 복사 | 브라우저가 요청한 화면과 파일을 Nginx에서 직접 제공 |

[재배포](../deploy/README.md#재배포)할 때는 PostgreSQL을 유지한 채 백엔드 한 개를 교체하므로 API가 잠시 중단될 수 있다.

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
| `ALGOSTEADY_RELEASE_VERSION` | 로그에 표시할 배포 버전 | `local` | 기본값 사용 |
