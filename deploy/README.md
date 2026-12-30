# 운영 배포

`main` 병합 시에는 [전체 검증](../docs/testing.md)까지만 실행한다.

운영 배포는 GitHub Actions에서 직접 시작한다.

[구성](#구성) · [서버 준비](#서버-준비) · [GitHub 설정](#github-설정) · [배포](#github-actions로-배포) · [재배포](#재배포) · [복구](#복구)

<br>

## 구성

호스트 Nginx는 도메인과 HTTPS를 관리하고 프로젝트마다 다른 루프백 포트로 요청을 보낸다.

| 요청 경로 | 처리 대상 |
| --- | --- |
| AlgoSteady 도메인의 모든 요청 | 호스트 Nginx → `127.0.0.1:18080` → 프론트엔드 컨테이너의 `8080` |
| 화면과 정적 파일 | [프론트엔드 Nginx](frontend/nginx.conf)가 이미지에 포함된 React 파일 제공 |
| `/api`, `/oauth2`, `/login/oauth2` | 프론트엔드 Nginx → `backend:9090` |
| DB 조회와 저장 | 백엔드 → `postgres:5432` |
| 예제 실행과 채점 | 백엔드 → 전용 Rootless Docker 데몬 → 임시 컨테이너 |

[운영용 Compose](compose.yaml)는 프론트엔드 포트만 호스트의 루프백 주소에 연결한다.

백엔드와 DB는 내부 네트워크에서 서비스 이름으로 통신한다.

<br>

## 서버 준비

`algosteady` 계정의 Rootless Docker에서 모든 서비스를 실행한다.

| 서버 경로 | 용도 |
| --- | --- |
| `/home/algosteady/app/.env` | [환경변수 양식](.env.example)에 따라 설정한 DB, OAuth, 접속 주소와 실행 경로 |
| `runners/` | [언어별 채점 이미지 소스](../runners/)와 같은 디렉터리 구조 및 Dockerfile |
| `runner-work/` | 호스트와 백엔드에서 같은 절대 경로로 공유하는 작업 폴더 |
| `logs/` | [백엔드 로그](../docs/architecture.md#로그) |
| `releases/` | 배포별 설정과 직전 버전의 백업 |
| `compose.yaml` | 첫 배포 때 생성하는 이미지 다이제스트가 포함된 설정 |

상대 경로의 기준은 `/home/algosteady/app/`이다.

`.env`는 계정 소유자만 읽고 쓸 수 있게 설정한다.

- `DOCKER_SOCKET` — 전용 데몬의 `/run/user/<UID>/docker.sock`
- `RUNNER_WORKSPACE` — `/home/algosteady/app/runner-work`
- `FRONTEND_URL` — 마지막 `/`를 제외한 HTTPS 주소

Google OAuth 리디렉션 URI는 `FRONTEND_URL` 뒤에 `/login/oauth2/code/google`을 붙인 주소다.

<br>

### 채점 환경

서버에서 [언어별 이미지](../docs/testing.md#전체-검증)를 미리 빌드한다.

배포 스크립트는 서버의 Dockerfile 체크섬과 이미지 태그를 확인한다.

Dockerfile을 변경했다면 서버에서도 소스를 갱신하고 해당 이미지를 다시 빌드해야 한다.

[Rootless 자원 제한](https://docs.docker.com/engine/security/rootless/tips/#limiting-resources)에는 cgroup v2와 systemd가 필요하다.

| 실행 컨테이너의 확인 경로 | 기대값 |
| --- | --- |
| `/sys/fs/cgroup/cpu.max` | CPU 1개 분량 |
| `/sys/fs/cgroup/memory.max` | 512 MiB |
| `/sys/fs/cgroup/pids.max` | 128개 |

<br>

## GitHub 설정

### 최초 설정

저장소의 **Settings → Environments**에서 `production`을 만들고 배포 허용 브랜치를 `main`으로 제한한다.

서버의 `algosteady` 계정에 배포 전용 공개 키를 등록하고 아래 값을 **Environment secrets**에 저장한다.

| 이름 | 값 |
| --- | --- |
| `DEPLOY_HOST` | SSH로 접속할 서버의 도메인 이름 |
| `DEPLOY_SSH_KEY` | 등록한 공개 키와 짝을 이루는 배포 전용 개인 키 전문 |
| `DEPLOY_KNOWN_HOSTS` | 서버에서 지문을 확인한 해당 도메인의 `known_hosts` 항목 |

배포 전용 키는 SSH 기본 포트 22로 비대화형 접속이 가능해야 한다.

<br>

### 비공개 GHCR 이미지

[배포 작업](../.github/workflows/ci-cd.yml)만 `GITHUB_TOKEN`에 패키지 쓰기 권한을 부여한다.

| 이미지 | 포함 내용 |
| --- | --- |
| [프론트엔드](frontend/Dockerfile) | React 빌드 결과와 내부 Nginx |
| [백엔드](backend/Dockerfile) | Java 21, 과제 콘텐츠를 포함한 JAR와 Docker CLI |

기존 패키지는 게시 전에, 새 패키지는 첫 게시 후에 GitHub에서 **Private** 상태를 확인한다.

서버의 `algosteady` 계정에서는 [GHCR 읽기 권한](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-container-registry)이 있는 계정으로 로그인한다.

```bash
read -r -p 'GitHub 계정명: ' github_user
docker login ghcr.io --username "$github_user"
```

암호 입력란에 `read:packages` 권한만 부여한 개인 액세스 토큰(classic)을 입력한다.

<br>

## GitHub Actions로 배포

1. 첫 배포 전에는 [서버 준비](#서버-준비)와 [GitHub 설정](#github-설정)을 마친다.
2. **Actions → CI/CD → Run workflow**에서 `main`을 선택한다.
3. **Deploy to production**을 체크하고 **Run workflow**를 누른다.
4. 배포 후 [화면과 API](#반영-확인)를 확인한다.

체크하지 않으면 전체 검증만 실행한다.

<br>

### 배포 순서

| 단계 | 작업 |
| --- | --- |
| 검증 | 백엔드 전체 검증과 프론트엔드 검증을 병렬 실행 |
| [이미지 게시](publish.sh) | 검증을 통과한 커밋으로 이미지를 빌드하고 `sha-<커밋 SHA>` 태그로 GHCR에 게시 |
| 전송 | 최신 `main`인지 확인하고 SSH로 Compose 파일, 배포 스크립트와 채점 이미지 소스의 체크섬 전송 |
| [서버 교체](release.sh) | 이미지 다운로드, 기존 Compose와 DB 백업, 백엔드와 프론트엔드 교체 |
| 확인 | 프로젝트 진입 포트에서 React 화면과 학습 목록 API 응답 확인 |

[Compose 원본](compose.yaml)의 두 이미지 주소에는 빌드 결과의 다이제스트를, 백엔드 로그의 배포 버전에는 커밋 SHA를 기록한다.

같은 커밋을 다시 빌드해도 배포 당시의 이미지 조합을 구분할 수 있다.

서버에서는 `.env`의 운영 설정을 읽고, 릴리스 기록은 `releases/<커밋 SHA>-<실행 ID>-<시도 번호>/`에 남긴다.

<br>

### 첫 배포

기존 Compose 설정과 DB 볼륨이 모두 없으면 PostgreSQL을 먼저 시작한다.

백엔드는 DB가 연결을 받을 준비를 마친 뒤 [Flyway 마이그레이션](../backend/src/main/resources/db/migration/)을 적용한다.

프로젝트 포트에서 응답을 확인한 뒤 [호스트 Nginx](nginx.conf)의 `location /`을 HTTPS 사이트에 적용한다.

기존 인증서와 HTTP 리디렉션은 유지한다.

<br>

## 재배포

기존 PostgreSQL 컨테이너와 데이터 볼륨은 유지한다.

- 메모리에 남은 채점 작업은 백엔드 교체 시 사라질 수 있으므로 대기·실행 중인 작업이 없는지 확인한다.
- [등록한 과제](../docs/content.md#기존-db와-내용이-다를-때)의 내용이 바뀌었다면 콘텐츠 버전을 확인한다.
- 서버의 `compose.yaml`은 배포 직전 백업에 사용하므로 저장소의 원본으로 덮어쓰지 않는다.

<br>

### 반영 확인

| 확인 대상 | 기대 결과 |
| --- | --- |
| 배포 스크립트 | 프론트엔드를 거쳐 `/index.html`에서 React 루트 요소, `/api/exercises`에서 JSON 응답 확인 |
| HTTPS | 학습 목록 직접 접속 및 새로고침 시 화면 표시 |
| Google OAuth | 로그인 후 학습 목록으로 복귀 |
| 제출 | 과제별 제출 기록과 달력에서 같은 풀이 조회 |

교체 중에는 화면과 API가 잠시 중단될 수 있다.

<br>

## 복구

배포 실패 시 자동으로 롤백하지 않는다.

1. 실패한 릴리스의 `backup/compose.yaml`과 `backup/postgres.dump`를 확인한다.
2. 이전 버전과 현재 DB 스키마 및 과제 버전의 호환성을 확인한다.
3. 호환된다면 백업한 Compose 설정을 앱 루트에 복원하고 이전 이미지를 다시 실행한다.

```bash
cd /home/algosteady/app
docker compose pull backend frontend
docker compose up -d --no-deps backend frontend
```

이미지를 되돌려도 이미 적용한 DB 마이그레이션과 과제 등록 내역은 남는다.

DB 복원이 필요하면 백업 이후에 발생한 변경부터 확인한다.

첫 배포에는 이전 백업이 없다.

DB 시작에 실패하면 원인을 해결한 뒤 앱 루트에서 `docker compose up -d --wait postgres`를 실행하고 배포를 다시 요청한다.
