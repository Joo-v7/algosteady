# 로컬 실행과 테스트

처음 실행한다면 [로컬 실행](#로컬-실행)부터 시작하세요.

테스트만 할 때는 로컬 DB와 Google 로그인 설정이 필요 없습니다.

[백엔드 테스트](#백엔드-테스트) · [전체 검증](#전체-검증) · [프론트엔드 검증](#프론트엔드-검증) · [GitHub Actions](#github-actions)

<br>

## 로컬 실행

JDK 21, Node.js 24, Docker Compose가 포함된 Docker를 준비하세요.

macOS 또는 Linux에서 Bash나 Zsh 터미널 두 개를 열고 각각 저장소 루트로 이동합니다.

첫 번째 터미널에서 1~3단계를 진행합니다.

<br>

### 1. 환경변수 준비

저장소 루트에 `.env`가 없다면 예시 파일을 복사한 뒤 아래 항목을 채우세요.

```bash
cp -n .env.example .env
```

| `.env` 항목 | 설정할 값 |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | 로컬 DB 이름, 사용자 이름, 비밀번호 |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | 백엔드 시작에 필요한 Google OAuth 웹 클라이언트 인증 정보 |
| `FRONTEND_URL` | 프론트엔드 주소, 기본값은 `http://localhost:5173` |

[Google OAuth 웹 클라이언트](https://developers.google.com/identity/protocols/oauth2/web-server#creatingcred)에 다음 리디렉션 URI를 등록합니다.

`http://localhost:5173/login/oauth2/code/google`

브라우저가 `5173` 포트로 돌아오면 Vite가 로그인 요청을 백엔드로 전달합니다.

<br>

### 2. DB와 실행 이미지 준비

```bash
docker compose up -d --wait postgres
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
```

<br>

### 3. 백엔드 실행

앞에서 작성한 `.env`를 불러와 `dev` 프로필로 실행합니다.

```bash
set -a
source .env
set +a
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

백엔드 로그에 `Started BackendApplication`이 표시되면 터미널을 열어 둡니다.

<br>

### 4. 두 번째 터미널에서 프론트엔드 실행

저장소 루트에서 [학습 목록 API](api.md#엔드포인트)의 응답 코드를 확인합니다.

```bash
curl --silent --show-error --fail --output /dev/null --write-out '%{http_code}\n' http://localhost:9090/api/exercises
```

`200`이 나오면 프론트엔드를 실행합니다.

응답이 없거나 오류가 나면 첫 번째 터미널에서 백엔드 로그를 확인하세요.

```bash
cd frontend
npm ci
npm run dev
```

<br>

### 5. 동작 확인

**로그인 없이 예제 실행하기**

1. [학습 목록](http://localhost:5173/exercises)에서 **이진 탐색 · 반복**을 엽니다.
2. 학습하기에서 기준 코드를 복사합니다.
3. 실습하기 편집기의 내용을 복사한 코드로 교체하고 **실행**을 누릅니다.

다음 두 줄이 순서대로 나오면 공개 예제를 통과한 것입니다.

```text
SEARCH 7
SEARCH -1
```

**로그인 후 제출 기록 확인하기**

1. 같은 코드를 제출해 채점 기준 8개와 테스트 25개를 모두 통과하는지 확인합니다.
2. 제목 옆에서 언어를 바꾸고 해당 언어의 기준 코드도 제출합니다.
3. 제출 기록에서 **전체**와 각 언어를 번갈아 선택해 제출한 코드가 맞는지 확인합니다.
4. 마이페이지에서 초록색으로 표시된 날짜를 누릅니다.

같은 [학습일](architecture.md#오늘의-학습)에 두 번 제출했다면 달력에는 두 풀이가 함께 표시됩니다.

두 풀이가 모두 정답이어도 해결한 문제 수는 한 번만 늘어납니다.

<br>

### 6. 로컬 실행 종료

프론트엔드와 백엔드 터미널에서 각각 `Ctrl+C`를 누릅니다.

저장소 루트에서 데이터 볼륨을 유지한 채 PostgreSQL을 중지합니다.

```bash
docker compose stop postgres
```

<br>

### 실행 중 문제가 생길 때

| 증상 | 확인할 내용 |
| --- | --- |
| 콘텐츠 등록 중 백엔드 종료 | 시작 로그의 과제 ID·버전과 [기존 DB의 콘텐츠](content.md#기존-db와-내용이-다를-때) 대조 |
| 학습 목록은 보이지만 코드 실행 실패 | 백엔드 실행 계정에서 `docker version`과 `docker image ls`로 데몬 연결과 이미지 태그 확인 |
| 로그인 후 서비스로 돌아오지 않음 | 접속 주소, `FRONTEND_URL`, 리디렉션 URI의 프로토콜·호스트·포트 대조 |
| 다른 계정에서 이전 초안이 보임 | 같은 브라우저 프로필에서는 과제·버전·언어별 초안 공유 |

<br>

## 백엔드 테스트

JDK 21을 준비하고 `backend/`에서 필요한 명령 하나만 실행하세요.

실제로 Docker에서 전체 과제의 코드를 채점하려면 [전체 검증](#전체-검증)을 선택하세요.

| 명령 | 검증 범위 | 준비 사항 |
| --- | --- | --- |
| `./mvnw test` | 단위 테스트, HTTP 요청 검증, 콘텐츠 규격 | JDK 21 |
| `./mvnw verify` | 위 테스트와 PostgreSQL 통합 테스트, 고정 배열 스택의 언어별 예제 실행·제출 API | Docker 실행 |
| `./mvnw verify -Pfull` | 기본 검증, 전체 과제의 언어별 실행 및 제출, 기준 코드와 대표 오답 채점, 실행 제한 및 동시 처리 검증 | Docker와 언어별 실행 이미지 |

`verify`는 Testcontainers와 Flyway로 테스트 전용 PostgreSQL과 스키마를 준비합니다.

테스트가 끝나면 임시 컨테이너를 정리합니다.

<br>

## 전체 검증

저장소 루트에서 시작합니다.

로컬 실행 단계에서 이미지를 빌드했다면 Dockerfile이 바뀐 경우에만 다시 빌드하세요.

```bash
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
cd backend
./mvnw verify -Pfull
```

성공하면 Maven에 `BUILD SUCCESS`가 표시되고 `backend/target/`에 실행 JAR가 생성됩니다.

<br>

## 프론트엔드 검증

저장소 루트에서 Node.js 24로 실행합니다.

```bash
cd frontend
npm ci
npm run lint
npm test
npm run build
```

빌드한 정적 파일은 `frontend/dist/`에 생성됩니다.

<br>

## GitHub Actions

[GitHub Actions 워크플로](../.github/workflows/ci.yml)는 프론트엔드와 백엔드를 병렬로 검증합니다.

| 실행 시점 | 백엔드 | 프론트엔드 |
| --- | --- | --- |
| `dev`에 푸시 | 기본 검증 | 의존성 설치, 린트, 타입 검사, 테스트, 빌드 |
| `main` 대상 PR, `main`에 푸시, 수동 실행 | 언어별 이미지 빌드 후 전체 검증 | 동일 |

서버 반영은 [수동 배포 절차](../deploy/README.md)를 따릅니다.
