# 로컬 실행과 테스트

[서비스 실행](#로컬-실행) · [백엔드 테스트](#백엔드-테스트) · [전체 검증](#전체-검증) · [프론트엔드 검증](#프론트엔드-검증) · [GitHub Actions](#github-actions)

테스트만 실행할 때는 로컬 DB와 Google 로그인 설정을 건너뛰고 [백엔드 테스트](#백엔드-테스트) 또는 [프론트엔드 검증](#프론트엔드-검증)부터 시작합니다.

<br>

## 로컬 실행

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

기본 주소를 사용한다면 [Google OAuth 웹 클라이언트 설정](https://developers.google.com/identity/protocols/oauth2/web-server#creatingcred)에서 `http://localhost:5173/login/oauth2/code/google`을 승인된 리디렉션 URI로 등록합니다.

Vite가 로그인 콜백을 백엔드로 전달하므로 리디렉션 URI에는 브라우저가 접속하는 포트 `5173`을 사용합니다.

### 2. DB와 실행 이미지 준비

```bash
docker compose up -d --wait postgres
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
```

### 3. 백엔드 실행

직접 작성한 `.env`를 현재 셸에 불러온 뒤 개발 프로필로 실행합니다.

```bash
set -a
source .env
set +a
cd backend
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

### 4. 별도 터미널에서 프론트엔드 실행

저장소 루트에서 아래 명령을 실행해 [학습 목록 API](api.md#엔드포인트)가 HTTP 200을 반환하는지 확인합니다.

```bash
curl --silent --show-error --fail --output /dev/null --write-out '%{http_code}\n' http://localhost:9090/api/exercises
```

응답이 오지 않으면 백엔드 터미널에서 시작 로그를 확인합니다.

```bash
cd frontend
npm ci
npm run dev
```

[학습 목록](http://localhost:5173/exercises)을 열어 과제가 표시되는지 확인합니다.

```text
브라우저 → Vite (localhost:5173) → Spring Boot (localhost:9090) → PostgreSQL (localhost:5432)
```

### 5. 동작 확인

1. 학습 목록에서 **이진 탐색 · 반복**을 열고 C 또는 Python을 선택합니다.
2. 학습하기에서 기준 코드를 복사한 뒤 실습하기의 편집기 내용 전체를 교체합니다.
3. **실행**을 눌러 출력이 순서대로 `SEARCH 7`, `SEARCH -1`인지 확인합니다.
4. 로그인 후 같은 과제와 언어를 선택해 제출하고, 제출 기록에서 채점 기준 8개와 테스트 케이스 25개가 모두 통과했는지 확인합니다.

### 6. 로컬 실행 종료

프론트엔드와 백엔드 터미널에서 각각 `Ctrl+C`를 누릅니다.

저장소 루트에서 다음 명령을 실행하면 DB 볼륨을 유지한 채 로컬 PostgreSQL을 중지합니다.

```bash
docker compose stop postgres
```

<br>

## 백엔드 테스트

JDK 21을 준비한 뒤 `backend/`에서 확인하려는 범위에 맞는 명령 하나를 실행합니다.

테스트에는 `.env`나 Google OAuth 인증 정보가 필요하지 않습니다.

기본 검증은 테스트 전용 PostgreSQL에서 API와 저장 동작을 확인하고, 전체 검증은 사용자 코드를 실행하는 Docker 환경까지 확인합니다.

| 명령 | 검증 범위 | 준비 사항 |
| --- | --- | --- |
| `./mvnw test` | 단위 테스트, HTTP 요청 검증, 콘텐츠 규격 | JDK 21 |
| `./mvnw verify` | 위 테스트와 PostgreSQL 통합 테스트, 고정 배열 스택의 C·Python 실행 요청 및 제출 API | Docker 실행 |
| `./mvnw verify -Pfull` | 기본 검증, 전체 과제의 C·Python 실행 및 제출, 기준 코드와 대표 오답 채점, 실행 제한 및 동시 처리 검증 | Docker와 C·Python 실행 이미지 |

`verify`는 Testcontainers와 Flyway로 테스트 전용 PostgreSQL과 스키마를 준비하고, 테스트가 끝나면 임시 컨테이너를 정리합니다.

<br>

## 전체 검증

저장소 루트에서 시작합니다.

실행 이미지는 처음 사용하거나 해당 Dockerfile을 변경했을 때 빌드합니다.

```bash
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python
cd backend
./mvnw verify -Pfull
```

성공하면 Maven에 `BUILD SUCCESS`가 표시되고 `backend/target/`에 실행 JAR가 생성됩니다.

<br>

## 프론트엔드 검증

저장소 루트에서 시작합니다.

Node.js 24를 사용합니다.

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
| `main` 대상 PR, `main`에 푸시, 수동 실행 | C·Python 이미지 빌드 후 전체 검증 | 동일 |

서버 반영은 [수동 배포 절차](../deploy/README.md)를 따릅니다.
