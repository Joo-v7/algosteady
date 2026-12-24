# AlgoSteady

자료구조와 알고리즘의 동작을 단계별로 살펴보고, 브라우저에서 직접 구현한 코드를 채점받는 웹 서비스입니다.

[14개 분류, 56개 과제](docs/curriculum.md)를 C17과 Python 3.14로 실습할 수 있습니다.

고정 배열 스택에서는 값을 넣고 꺼낼 때 `top`이 움직이는 과정을 살펴본 뒤, 직접 작성한 함수가 빈 스택과 가득 찬 스택에서도 올바르게 동작하는지 확인합니다.

[주요 기능](#주요-기능) · [시스템 구조](#시스템-구조) · [저장소 구조](#저장소-구조) · [기술 스택](#기술-스택) · [테스트와 로컬 실행](#테스트와-로컬-실행) · [관련 문서](#관련-문서)

## 주요 기능

### 1. 오늘의 학습과 학습 목록

- 한국 시간 오전 6시에 갱신되는 오늘의 과제
- 분류와 과제 이름으로 실습 검색

![오늘의 학습과 분류별 실습 검색 화면](docs/images/catalog.png)

### 2. 학습하기

- 입력 예시에 따른 자료구조의 상태 변화와 알고리즘의 실행 과정 확인
- 선택한 언어의 기준 코드 조회

![학습 단계와 시각화](docs/images/study.png)

### 3. 실습하기

- 로그인 없이 코드 작성 및 공개 예제 실행
- 브라우저에 언어별 초안 자동 저장
- 예제의 기대 출력과 실제 출력 비교

![코드 편집기와 실행 결과](docs/images/exercise.png)

### 4. 제출 기록

- 로그인 후 전체 테스트에 코드 제출
- 과제와 언어별로 이전 제출 목록 조회
- 제출 당시의 코드와 채점 기준별 통과 여부 확인

![제출 기록](docs/images/submission.png)

### 5. 마이페이지

- 오늘의 학습 상태와 연속·누적 완료 일수 확인
- 연간 달력에서 완료한 날짜를 선택해 처음 통과한 제출 코드 조회

![마이페이지의 학습 현황과 연간 달력](docs/images/mypage.png)

## 시스템 구조

```mermaid
flowchart LR
    UI["React · Monaco Editor"] -->|예제 실행 또는 제출| API["Spring Boot API"]
    API --> Queue["공용 메모리 대기열"]
    Queue --> Pool["공용 작업자 2개"]
    Pool -->|작업마다 생성·정리| Docker["C 또는 Python 컨테이너"]
    Docker -->|실행 결과| Pool
    Pool -->|예제 결과| API
    API -->|예제 결과 또는 제출 ID| UI
    Pool -->|채점 종료 후 제출과 결과 저장| DB[("PostgreSQL")]
    API -->|제출 기록 조회| DB
```

### 주요 설계 결정

| 설계 | 해결하려는 문제 | 구현 방식 |
| --- | --- | --- |
| [예제 실행](backend/src/main/java/com/algosteady/judging/service/RunService.java) | 코드 작성 중 공개 예제 하나를 바로 확인 | 코드와 결과를 DB에 남기지 않고 같은 요청에 결과 반환 |
| [공용 메모리 대기열](backend/src/main/java/com/algosteady/judging/runner/service/ExecutionPool.java) | 서버 자원에 맞춰 동시 실행 수를 제한 | 두 작업자가 공용 대기열에서 순서대로 작업을 꺼내 한 번에 하나씩 실행 |
| [제출 기록](backend/src/main/java/com/algosteady/judging/service/GradingStore.java) | 채점 진행 상황을 보여주고 성공과 실패 모두 보존 | 진행 중에는 메모리에서 조회하고 종료 후 제출 원본과 테스트 결과를 함께 저장 |
| [작업별 Docker 컨테이너](backend/src/main/java/com/algosteady/judging/runner/infrastructure/DockerExecutionSession.java) | 사용자 코드의 자원 사용과 네트워크 접근 제한 | 네트워크를 차단하고 CPU·메모리 한도를 지정한 컨테이너에서 테스트마다 새 프로세스 실행 |
| [실행과 판정 분리](backend/src/main/java/com/algosteady/judging/domain/TestVerdict.java) | C와 Python의 실행 결과를 같은 방식으로 판정 | 실행기가 수집한 출력과 종료 상태를 백엔드에서 기대값과 비교 |
| [제출 당시 기준 보존](backend/src/main/java/com/algosteady/submission/service/SubmissionService.java) | 과제가 바뀐 뒤에도 이전 결과를 당시 기준으로 조회 | 작업 ID로 제출 코드와 결과를 연결하고 콘텐츠를 버전별로 저장 |

[실행과 제출](docs/architecture.md#실행과-제출) · [데이터 모델](docs/architecture.md#데이터-모델) · [서버 요청 경로](docs/architecture.md#서버의-요청-경로)

진행 중인 작업은 백엔드 한 대의 메모리에서 관리하므로 저장 전에 서버를 재시작하면 해당 제출이 사라질 수 있습니다.

## 저장소 구조

```text
algosteady/
├── .github/        GitHub Actions 테스트·빌드 워크플로
├── frontend/       React 화면, 코드 편집기, API 호출
├── backend/        Spring Boot API, 인증, 학습 기록, 실행·채점 처리
├── content/        과제별 설명, 시각화 단계, 언어별 코드와 테스트
├── runners/        C·Python 실행 환경을 만드는 Dockerfile
├── deploy/         서버용 Compose, 백엔드 Dockerfile, Nginx 설정
├── docs/           학습 목록, 설계, API, 콘텐츠 작성 규격
├── compose.yaml    로컬 개발용 PostgreSQL
└── .env.example    로컬 환경변수 양식
```

고정 배열 스택을 예로 들면 [과제 설명과 시각화 단계](content/stack-array/exercise.json)는 두 언어가 공유합니다.

- [C](content/stack-array/c)와 [Python](content/stack-array/python) 폴더에 시작 코드, 기준 코드, 사용자 함수 호출 코드, 테스트를 각각 보관
- 백엔드 빌드 시 `content/`를 JAR에 포함
- 서버에서는 Nginx가 `frontend/dist/`를 제공하고 API 요청을 백엔드로 전달

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| 웹 화면 | React, TypeScript, Vite, Monaco Editor |
| API·인증 | Java 21, Spring Boot, Spring Security, Google OAuth 2.0 |
| 데이터 저장 | PostgreSQL 18, Spring Data JPA, Flyway |
| 테스트 | JUnit, Mockito, MockMvc, Testcontainers, Node.js 테스트 러너 |
| 지속적 통합 | GitHub Actions |
| 실행·배포 | Docker, Docker Compose, Nginx |

## 테스트와 로컬 실행

### 자동 검증

[GitHub Actions 워크플로](.github/workflows/ci.yml)는 프론트엔드와 백엔드를 병렬로 검증합니다.

| 실행 시점 | 백엔드 | 프론트엔드 |
| --- | --- | --- |
| `dev`에 푸시 | 기본 검증 | 의존성 설치, 린트, 타입 검사, 테스트, 빌드 |
| `main` 대상 PR, `main`에 푸시, 수동 실행 | C·Python 이미지 빌드 후 전체 검증 | 동일 |

서버 반영은 [수동 배포 절차](deploy/README.md)를 따릅니다.

### 백엔드 테스트

JDK 21을 준비한 뒤 `backend/`에서 확인하려는 범위에 맞는 명령 하나를 실행합니다.

테스트에는 `.env`나 Google OAuth 인증 정보가 필요하지 않습니다.

기본 검증은 테스트 전용 PostgreSQL에서 API와 저장 동작을 확인하고, 전체 검증은 사용자 코드를 실행하는 Docker 환경까지 확인합니다.

| 명령 | 검증 범위 | 준비 사항 |
| --- | --- | --- |
| `./mvnw test` | 단위 테스트, HTTP 요청 검증, 콘텐츠 규격 | JDK 21 |
| `./mvnw verify` | 위 테스트와 PostgreSQL 통합 테스트, 고정 배열 스택의 C·Python 실행 요청 및 제출 API | Docker 실행 |
| `./mvnw verify -Pfull` | 위 테스트와 전체 과제·언어의 실행 응답과 제출 저장, 기준 코드 실행, 대표 오답, 실행 제한, 실제 작업자 처리 | Docker와 C·Python 실행 이미지 |

`verify`는 Testcontainers와 Flyway로 테스트 전용 PostgreSQL과 스키마를 준비하고, 테스트가 끝나면 임시 컨테이너를 정리합니다.

<details>
<summary>전체 검증용 이미지 빌드와 프론트엔드 테스트</summary>

각 명령 블록은 저장소 루트에서 시작합니다.

**백엔드 전체 검증**

실행 이미지는 처음 사용하거나 해당 Dockerfile을 변경했을 때 빌드합니다.

```bash
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
cd backend
./mvnw verify -Pfull
```

**프론트엔드 테스트와 빌드**

Node.js 24를 사용합니다.

```bash
cd frontend
npm ci
npm run lint
npm test
npm run build
```

</details>

<details>
<summary>로컬에서 서비스 실행하기</summary>

| 항목 | 준비 사항 |
| --- | --- |
| 실행 환경 | JDK 21, Node.js 24, Docker Compose가 포함된 Docker |
| 터미널 | macOS 또는 Linux의 Bash·Zsh |
| 시작 위치 | 각 터미널에서 저장소 루트 |

### 1. 환경변수 준비

`.env`가 없을 때만 예시 파일을 복사합니다.

```bash
cp -n .env.example .env
```

| `.env` 항목 | 설정할 값 |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | 로컬 DB 이름, 사용자 이름, 비밀번호 |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | 백엔드 시작에 필요한 Google OAuth 웹 클라이언트 인증 정보 |
| `FRONTEND_URL` | 프론트엔드 주소, 기본값은 `http://localhost:5173` |

기본 주소를 사용한다면 [Google Console](https://developers.google.com/identity/protocols/oauth2/web-server#creatingcred)에 `http://localhost:5173/login/oauth2/code/google`을 승인된 리디렉션 URI로 등록합니다.

### 2. DB와 실행 이미지 준비

```bash
docker compose up -d --wait postgres
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
```

### 3. 백엔드 실행

```bash
set -a
source .env
set +a
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

### 4. 별도 터미널에서 프론트엔드 실행

```bash
cd frontend
npm ci
npm run dev
```

[학습 목록](http://localhost:5173/exercises)을 열어 과제가 표시되는지 확인합니다.

```text
브라우저 → Vite (localhost:5173) → Spring Boot (localhost:9090) → PostgreSQL (localhost:5432)
```

</details>

## 관련 문서

[학습 목록](docs/curriculum.md) · [아키텍처](docs/architecture.md) · [API 명세](docs/api.md) · [콘텐츠 작성 규격](docs/content.md) · [서버 배포](deploy/README.md)
