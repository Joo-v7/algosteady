# 서버 배포

처음 설치할 때는 [배포 준비](#배포-준비) → [컨테이너 실행](#컨테이너-실행) → [Nginx 연결](#nginx-연결) 순서로 진행한다.

운영 중인 서버에 새 버전을 올릴 때는 [재배포](#재배포)부터 읽는다.

> **데이터 보존** — `docker compose down -v`는 DB 볼륨까지 삭제하므로 배포 과정에서 사용하지 않는다.

<br>

## 구성

호스트의 Nginx가 React 정적 파일을 제공하고 API와 로그인 요청을 백엔드로 보낸다.

백엔드는 전용 Rootless Docker 데몬에 연결해 예제 실행과 채점에 필요한 컨테이너를 만든다.

| 작업 | 실행 위치와 계정 |
| --- | --- |
| 빌드와 검증 | 개발 PC의 저장소 루트 |
| Docker 명령과 배포 파일 관리 | 서버의 `algosteady` 계정, `/home/algosteady/app` |
| 화면 파일 교체 | 서버의 `algosteady` 계정, `/var/www/algosteady` |
| Nginx 설정과 인증서 관리 | 서버의 관리자 계정 |

Nginx는 `sites-enabled/*` 설정을 읽는 구성을 기준으로 한다.

<br>

## 배포 준비

<br>

### 1. 서버 디렉터리 준비

`algosteady` 계정에 Rootless Docker가 구성되어 있어야 한다.

Docker 명령은 `algosteady` 계정에서 `sudo` 없이 실행한다.

```bash
docker context use rootless
docker info --format '{{json .SecurityOptions}}'
docker info --format 'cgroup={{.CgroupVersion}} driver={{.CgroupDriver}}'
mkdir -p /home/algosteady/app/runners /home/algosteady/app/frontend
mkdir -p /home/algosteady/app/runner-work /home/algosteady/app/logs
chmod 700 /home/algosteady/app
```

| 점검 항목 | 기대값 |
| --- | --- |
| 보안 옵션 | `rootless` 포함 |
| `DOCKER_HOST` | 미설정 또는 전용 데몬 소켓 |
| [자원 제한 조건](https://docs.docker.com/engine/security/rootless/tips/#limiting-resources) | `cgroup=2 driver=systemd` |

드라이버가 `none`이거나 자원 제한 경고가 나오면 제한이 적용될 때까지 실행 API 공개를 보류한다.

<br>

### 2. 배포 파일 전송

같은 소스에서 [백엔드 전체 검증](../docs/development.md#전체-검증)과 [프론트엔드 빌드](../docs/development.md#프론트엔드-검증)를 마친다.

파일을 서버의 `/home/algosteady/app` 아래에 다음 구조로 전송한다.

| 저장소의 원본 | 서버의 상대 경로 |
| --- | --- |
| `deploy/Dockerfile`, `deploy/.dockerignore` | `Dockerfile`, `.dockerignore` |
| [서버용 Compose](compose.yaml), [Nginx 설정](nginx.conf), [환경변수 양식](.env.example) | `compose.yaml`, `nginx.conf`, `.env.example` |
| `backend/target/`의 실행 JAR (`.jar.original` 제외) | `app.jar` |
| React 빌드 결과 | `frontend/dist/` |
| 언어별 실행 이미지 소스 | `runners/c/`, `runners/python/` |

`content/`는 백엔드 JAR에 포함되므로 별도로 전송할 필요가 없다.

<br>

### 3. 운영 환경변수 설정

**재배포할 때는 기존 `.env`를 유지한다.**

최초 배포 시에만 아래 명령으로 환경변수 파일을 만든다.

```bash
cd /home/algosteady/app
cp -n .env.example .env
chmod 600 .env

# 출력된 경로를 .env의 DOCKER_SOCKET에 입력
echo /run/user/$(id -u)/docker.sock
nano .env
```

| 환경변수 | 설정 |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | DB 이름·계정·비밀번호 |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google OAuth 자격 증명 |
| `FRONTEND_URL` | 브라우저의 접속 주소로, 프로토콜을 포함하고 마지막 `/`는 제외 |
| `DOCKER_SOCKET` | `algosteady` 전용 Rootless 소켓 경로 |
| `RUNNER_WORKSPACE` | 호스트·백엔드에서 공유할 동일한 절대 경로 |

`.env`와 `nginx.conf`에는 같은 호스트 이름을 사용한다.

| 환경 | `FRONTEND_URL` | Nginx `server_name` |
| --- | --- | --- |
| 내부망 확인 | `http://192.168.0.10` | `192.168.0.10` |
| [HTTPS 적용 후](#4-외부-공개-전-확인) | `https://algosteady.example.com` | `algosteady.example.com` |

표의 예시 주소는 서버의 IP나 실제 도메인으로 교체한다.

Compose가 운영 프로필을 `prod`로, DB 호스트를 `postgres`로 지정한다.

- **빈 DB** — Flyway가 [초기 스키마](../backend/src/main/resources/db/migration/V1__init.sql)부터 적용
- **기존 DB** — 적용 이력에 없는 마이그레이션만 실행

<br>

## 컨테이너 실행

`algosteady` 계정에서 실행 이미지를 빌드한 뒤 백엔드와 PostgreSQL을 시작한다.

언어별 이미지 빌드는 최초 배포와 해당 Dockerfile 변경 시에만 필요하다.

```bash
cd /home/algosteady/app
docker build -t algosteady-runner-c:14.4.0 runners/c
docker build -t algosteady-runner-python:3.14.10 runners/python

# 필수 환경변수 확인 후 컨테이너 시작
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs --tail=50 backend
```

<br>

### 실행 후 확인

`docker compose ps`에서 백엔드가 `Up`이어도 Spring Boot는 아직 시작 중일 수 있다.

다음 명령은 Bash에서 학습 목록 API를 최대 12회 호출하고 HTTP 200을 받으면 종료한다.

```bash
check_algosteady_api() {
    local attempt status_code
    for attempt in {1..12}; do
        status_code=$(curl --silent --max-time 5 --output /dev/null --write-out '%{http_code}' \
            http://127.0.0.1:9090/api/exercises) || status_code=000
        if [ "$status_code" = 200 ]; then
            echo "API 준비 완료 (HTTP 200)"
            return 0
        fi
        sleep 5
    done
    echo "API 기동 확인 실패 (마지막 상태 $status_code)" >&2
    return 1
}
check_algosteady_api
```

**API가 응답하지 않으면 다음 단계로 넘어가지 않는다.**

`docker compose logs --tail=100 backend`에서 시작 오류를 확인한다.

| 확인할 대상 | 정상 상태 |
| --- | --- |
| `docker compose ps` | PostgreSQL은 `healthy`, 백엔드는 실행 중 |
| `/api/exercises` | 과제 목록이 담긴 JSON 응답 |
| PostgreSQL | `algosteady_postgres_data` 볼륨 사용, 호스트 포트 미공개 |
| `docker compose exec backend docker version` | 클라이언트와 전용 데몬 버전이 모두 표시됨 |
| [애플리케이션 로그](../docs/architecture.md#로그) | `logs/backend/application.log`에 시작 기록이 남음 |

<br>

## Nginx 연결

<br>

### 1. 관리자 계정에서 사이트 최초 등록

저장소의 `nginx.conf`는 내부 연결을 확인하는 HTTP 설정이다.

관리자 계정에서 정적 파일 경로를 만들고 사이트 설정을 활성화한다.

```bash
sudo install -d -m 755 -o algosteady -g algosteady /var/www/algosteady
sudo install -m 644 /home/algosteady/app/nginx.conf /etc/nginx/sites-available/algosteady
sudo ln -s /etc/nginx/sites-available/algosteady /etc/nginx/sites-enabled/algosteady
sudo nginx -t && sudo systemctl reload nginx
```

<br>

### 2. `algosteady` 계정에서 프론트엔드 반영

```bash
cp -R /home/algosteady/app/frontend/dist/. /var/www/algosteady/
chmod -R u=rwX,go=rX /var/www/algosteady
```

<br>

### 3. 브라우저에서 확인

| 요청 | 기대 동작 |
| --- | --- |
| `/exercises` 직접 접속·새로고침 | React 학습 목록 표시 |
| `/index.html`과 파일명이 고정된 이미지 | 캐시를 재사용하기 전에 변경 여부 확인 |
| `/assets/`의 빌드 파일 | 파일명에 해시가 포함된 JS·CSS 등을 1년간 캐싱 |
| 존재하지 않는 `/assets/` 파일 | HTTP 404 반환 |
| `/api/exercises` | 백엔드가 학습 목록을 JSON으로 반환 |
| 고정 배열 스택의 공개 예제 | 언어별 기준 코드로 실행하면 통과하며 제출 기록은 그대로 유지 |

<br>

### 4. 외부 공개 전 확인

**실행 환경과 방화벽**

테스트 중 `docker stats --no-stream`과 실행 컨테이너의 `/sys/fs/cgroup/`에서 자원 제한을 확인한다.

| 항목 | 확인 파일 | 기대값 |
| --- | --- | --- |
| CPU | `cpu.max` | CPU 1개 분량 |
| 메모리 | `memory.max` | 512 MiB |
| 프로세스 수 | `pids.max` | 128개 |

웹 서비스에는 HTTP·HTTPS 포트만 공개하고 백엔드와 DB 포트는 외부 접근을 차단한다.

**HTTPS와 로그인**

1. 도메인을 서버에 연결하고 Nginx에 `server_name`과 인증서를 설정한다.
2. 관리자 계정에서 `sudo nginx -t && sudo systemctl reload nginx`를 실행한다.
3. `algosteady` 계정에서 `/home/algosteady/app/.env`의 `FRONTEND_URL`을 HTTPS 주소로 바꾼다.
4. `/home/algosteady/app`에서 `docker compose up -d --no-deps backend`를 실행한다.
5. Google에 실제 도메인의 [리디렉션 URI](https://developers.google.com/identity/protocols/oauth2/web-server#uri-validation)를 등록한다.

리디렉션 URI 예시는 `https://algosteady.example.com/login/oauth2/code/google`이다.

| 동작 | 기대 결과 |
| --- | --- |
| Google 로그인 | `/exercises`로 이동 |
| 기준 코드 제출 | 제출 목록과 상세의 채점 결과 일치 |
| 로그아웃 | 현재 세션 종료 |

<br>

## 재배포

<br>

### 1. 교체 전 확인

백엔드를 교체하면 메모리에 남아 있는 채점 작업이 사라질 수 있다.

1. 대기 중이거나 실행 중인 작업이 없는지 확인한다.
2. 기존 `app.jar`, `frontend/dist/`와 운영 DB를 별도 경로에 백업한다.
3. [기존 DB에 등록된 과제](../docs/content.md#기존-db와-내용이-다를-때)와 새 JAR의 콘텐츠를 대조한다.
4. 같은 소스에서 빌드한 백엔드와 프론트엔드를 준비한다.

**기준 코드의 주석이나 빈 줄만 바꿔도 같은 버전으로 다시 등록하면 서버 시작이 중단된다.**

| 기존 버전과의 차이 | 교체 전 조치 |
| --- | --- |
| 과제 동작·테스트·판정 기준 변경 | 콘텐츠 버전을 올려 JAR 다시 빌드 |
| 출시 준비 중 버전을 유지한 채 기준 코드의 서식만 변경 | 백업과 이전 배포본을 대조한 뒤 일치하는 기준 코드만 새 파일과 동기화 |
| 예상하지 못한 차이 | 교체를 멈추고 변경 원인 확인 |

운영 `.env`, PostgreSQL 컨테이너와 데이터 볼륨은 그대로 둔다.

<br>

### 2. 백엔드 교체

새 `app.jar`와 `frontend/dist/`를 전송한 뒤 `algosteady` 계정에서 실행한다.

컨테이너 교체 중에는 API가 잠시 중단될 수 있다.

```bash
cd /home/algosteady/app
docker compose build backend
docker compose up -d --no-deps --force-recreate backend
docker compose logs --tail=50 backend
```

<br>

### 3. 프론트엔드 교체

[기동 확인 명령](#실행-후-확인)으로 `/api/exercises`가 HTTP 200을 반환하는지 확인한다.

이미 열려 있는 탭에서 이전 파일을 요청할 수 있으므로 기존 `assets/`는 지우지 않는다.

새 파일을 모두 복사한 다음 `index.html`을 마지막에 교체한다.

```bash
cd /home/algosteady/app
(
    set -e
    web_root=/var/www/algosteady
    for file in frontend/dist/*; do
        [ "$file" = frontend/dist/index.html ] || cp -R "$file" "$web_root/"
    done
    chmod -R u=rwX,go=rX "$web_root"
    install -m 644 frontend/dist/index.html "$web_root/.index.html.new"
    mv -f "$web_root/.index.html.new" "$web_root/index.html"
)
```

<br>

### 4. 반영 확인

[컨테이너 상태와 시작 로그](#실행-후-확인)를 확인한다.

Nginx 설정도 바뀌었다면 관리자 계정에서 다음 두 단계를 진행한다.

1. 기존 도메인, HTTPS 설정과 심볼릭 링크를 유지하고 변경분만 반영한다.
2. `sudo nginx -t && sudo systemctl reload nginx`로 설정을 적용한다.

기존 탭을 새로고침하고 [학습 목록과 예제 실행](#3-브라우저에서-확인)을 확인한다.

로그인한 뒤 [제출 기록과 마이페이지](../docs/development.md#5-동작-확인)에서 같은 풀이를 조회할 수 있는지 확인한다.

<br>

### 교체 실패 시

새 백엔드가 기동하지 않으면 정적 파일 반영을 멈춘다.

시작 로그에서 환경변수, DB 마이그레이션, 콘텐츠 버전 오류를 확인한다.

이전 버전이 현재 DB 스키마와 등록된 콘텐츠를 처리할 수 있을 때만 이전 JAR와 정적 파일로 교체 절차를 반복한다.

JAR를 되돌려도 적용한 마이그레이션과 DB에 등록된 과제 버전은 유지된다.
