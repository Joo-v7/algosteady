# 서버 배포

호스트의 Nginx가 React 화면을 제공하고 `algosteady` 계정의 Rootless Docker가 백엔드와 PostgreSQL을 실행한다.

**최초 배포** [배포 준비](#배포-준비) → [컨테이너 실행](#컨테이너-실행) → [Nginx 연결](#nginx-연결)

**기존 서버** [재배포](#재배포)

이 절차는 호스트에 Nginx가 설치되어 있고 `sites-enabled/*`를 불러오는 서버를 기준으로 한다.

저장소의 HTTP 설정은 연결 확인용이다.

외부에 공개하기 전에는 전용 Docker의 자원 제한과 HTTPS, Google 로그인까지 확인한다.

<br>

## 구성

| 구성 요소 | 역할 |
| --- | --- |
| 호스트 Nginx | React 정적 파일 제공, API·OAuth 프록시 |
| Rootless Docker | `algosteady` 계정의 백엔드·PostgreSQL·C/Python 컨테이너 관리 |
| 백엔드 Docker CLI | 전용 데몬 소켓을 통한 실행·채점 컨테이너 생성 요청 |

<br>

## 배포 준비

### 1. 서버 디렉터리 준비

`algosteady` 계정에 Rootless Docker가 구성되어 있어야 한다.

전용 데몬을 사용하도록 이 계정에서 Docker 명령을 실행하며 `sudo docker`는 사용하지 않는다.

```bash
docker context use rootless
docker info --format '{{json .SecurityOptions}}'
docker info --format 'cgroup={{.CgroupVersion}} driver={{.CgroupDriver}}'
mkdir -p /home/algosteady/app/runners /home/algosteady/app/frontend
mkdir -p /home/algosteady/app/runner-work /home/algosteady/app/logs
```

보안 옵션에 `rootless`가 있는지 확인하고, `DOCKER_HOST`가 다른 데몬을 가리키고 있지 않은지도 확인한다.

[Docker의 Rootless 자원 제한 조건](https://docs.docker.com/engine/security/rootless/tips/#limiting-resources)에 따라 cgroup v2와 systemd가 필요하다.

드라이버가 `none`이거나 CPU·메모리·프로세스 제한 경고가 나오면 해당 제한이 동작하는지 확인한 뒤 실행 API를 공개한다.

### 2. 배포 파일 전송

로컬 저장소 루트에서 [백엔드 전체 검증](../docs/development.md#전체-검증)과 [프론트엔드 빌드](../docs/development.md#프론트엔드-검증)를 마친 뒤 같은 소스에서 생성한 JAR와 `dist/`를 준비한다.

`backend/target/`에서 확장자가 `.jar`인 실행 파일을 `app.jar`로 전송하고 `.jar.original`은 제외한다.

서버의 `/home/algosteady/app`을 기준으로 다음 위치에 파일을 전송한다.

| 저장소의 원본 | 서버의 상대 경로 |
| --- | --- |
| `deploy/Dockerfile`, `deploy/.dockerignore` | `Dockerfile`, `.dockerignore` |
| [서버용 Compose](compose.yaml), [Nginx 설정](nginx.conf), [환경변수 양식](.env.example) | `compose.yaml`, `nginx.conf`, `.env.example` |
| 빌드된 백엔드 JAR | `app.jar` |
| React 빌드 결과 | `frontend/dist/` |
| C·Python 실행 이미지 소스 | `runners/c/`, `runners/python/` |

`content/`는 백엔드 JAR에 포함되므로 별도로 전송할 필요가 없다.

### 3. 운영 환경변수 설정

**아래 복사 명령은 최초 배포에만 사용하고, 재배포할 때는 기존 `.env`를 유지한다.**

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

`.env`의 `FRONTEND_URL`과 `nginx.conf`의 `server_name`에 있는 `algosteady.example.com`을 실제 도메인으로 교체한다.

도메인 연결 전 내부망에서 확인할 때는 두 설정에 같은 서버 IP를 사용하고 `FRONTEND_URL`에만 `http://`를 붙인다.

이 단계에서는 학습 목록과 공개 예제 실행까지 확인하고, 로그인과 제출은 [HTTPS 설정 후](#4-외부-공개-전-확인)에 검증한다.

Compose가 운영 프로필을 `prod`로, DB 호스트를 `postgres`로 지정한다.

빈 DB에서는 Flyway가 [초기 스키마](../backend/src/main/resources/db/migration/V1__init.sql)를 적용하고, 이후에는 적용 이력에 없는 마이그레이션만 실행한다.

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

### 실행 후 확인

컨테이너가 실행 중이어도 Spring Boot가 기동하는 동안 연결이 끊기거나 빈 응답이 올 수 있다.

아래 Bash 명령은 API가 HTTP 200을 반환할 때까지 최대 12회 확인한다.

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

실패하면 `docker compose logs --tail=100 backend`에서 원인을 확인하고 다음 단계 진행을 멈춘다.

| 항목 | 확인할 내용 |
| --- | --- |
| 컨테이너 | `docker compose ps`에서 PostgreSQL 상태가 `healthy`이고 백엔드가 실행 중인지 확인 |
| 백엔드 | 시작 로그에 오류가 없고 `/api/exercises` 응답에 실제 과제 목록이 있는지 확인 |
| DB | 호스트에 포트를 공개하지 않고 `algosteady_postgres_data` 볼륨에 데이터 보관 |
| Docker 연결 | `docker compose exec backend docker version`에서 Docker CLI와 AlgoSteady 전용 데몬의 버전이 모두 표시되는지 확인 |
| 파일 로그 | 배포 디렉터리의 [`logs/backend/`](../docs/architecture.md#로그)에서 확인 |

> **주의** `docker compose down -v`는 DB 볼륨도 삭제하므로 일반 배포에서 사용하지 않는다.

<br>

## Nginx 연결

### 1. 관리자 계정에서 사이트 최초 등록

정적 파일 경로를 만들고 `sites-available`에 복사한 설정을 `sites-enabled`의 심볼릭 링크로 활성화한다.

```bash
sudo install -d -m 755 -o algosteady -g algosteady /var/www/algosteady
sudo install -m 644 /home/algosteady/app/nginx.conf /etc/nginx/sites-available/algosteady
sudo ln -s /etc/nginx/sites-available/algosteady /etc/nginx/sites-enabled/algosteady
sudo nginx -t && sudo systemctl reload nginx
```

### 2. `algosteady` 계정에서 프론트엔드 반영

```bash
cp -R /home/algosteady/app/frontend/dist/. /var/www/algosteady/
chmod -R u=rwX,go=rX /var/www/algosteady
```

### 3. 브라우저에서 확인

| 요청 | 기대 동작 |
| --- | --- |
| `/exercises` 직접 접속·새로고침 | React 학습 목록 표시 |
| `/index.html`과 파일명이 고정된 이미지 | 캐시를 재사용하기 전에 변경 여부 확인 |
| `/assets/`의 빌드 파일 | 파일명에 해시가 포함된 JS·CSS 등을 1년간 캐싱 |
| 존재하지 않는 `/assets/` 파일 | HTTP 404 반환 |
| `/api/exercises` | 백엔드가 학습 목록을 JSON으로 반환 |
| 고정 배열 스택의 공개 예제 | C·Python 각각 기준 코드로 실행하면 통과하며 제출 기록은 늘어나지 않음 |

### 4. 외부 공개 전 확인

- **실행 제한** — 테스트 중 `docker stats --no-stream`과 실행 컨테이너 안의 `/sys/fs/cgroup/{cpu.max,memory.max,pids.max}`에서 CPU 1개 분량, 메모리 512 MiB, PID 128개 제한이 적용되는지 확인
- **HTTPS** — 실제 도메인을 서버에 연결하고 Nginx의 `server_name`과 인증서를 설정한 뒤 `sudo nginx -t && sudo systemctl reload nginx`로 반영
- **서비스 주소** — `algosteady` 계정으로 `/home/algosteady/app/.env`의 `FRONTEND_URL`을 `https://` 주소로 변경한 후 같은 디렉터리에서 `docker compose up -d --no-deps backend` 실행
- **Google 로그인** — [리디렉션 URI 규칙](https://developers.google.com/identity/protocols/oauth2/web-server#uri-validation)에 따라 `https://algosteady.example.com/login/oauth2/code/google`의 도메인을 교체해 등록하고 로그인 후 `/exercises`로 돌아오는지 확인
- **제출** — 로그인 상태에서 기준 코드를 제출하고 채점 결과가 제출 목록과 상세에 일치하는지 확인한 뒤 로그아웃
- **네트워크** — 호스트 방화벽에서 웹 서비스에 필요한 포트만 허용하고 백엔드·DB 포트는 외부에 공개하지 않음

<br>

## 재배포

교체 전 기존 `app.jar`와 프론트엔드 빌드 결과를 별도 경로에 보관하고 대기·실행 중인 작업이 없는 시점을 선택한다.

새 `app.jar`와 `frontend/dist/`를 전송한 뒤 `algosteady` 계정에서 백엔드부터 교체한다.

```bash
cd /home/algosteady/app
docker compose build backend
docker compose up -d --no-deps --force-recreate backend
docker compose logs --tail=50 backend
```

[기동 확인 명령](#실행-후-확인)으로 `/api/exercises`의 HTTP 200 응답을 확인한 뒤 정적 파일을 반영한다.

```bash
cp -R frontend/dist/. /var/www/algosteady/
chmod -R u=rwX,go=rX /var/www/algosteady
```

| 대상 | 재배포 시 동작 |
| --- | --- |
| 백엔드 | 컨테이너 교체 중 API가 잠시 중단될 수 있음 |
| PostgreSQL | 기존 컨테이너와 데이터 볼륨 유지 |
| 프론트엔드 | 이미 열린 화면에서 이전 파일을 요청할 수 있어 이전 해시의 정적 파일도 유지 |

재배포 후 [컨테이너 상태](#실행-후-확인)와 [브라우저 응답](#3-브라우저에서-확인)을 다시 확인한다.

`nginx.conf`도 변경했다면 관리자 계정에서 기존 사이트 설정의 도메인과 HTTPS 설정을 유지한 채 변경분만 반영한다.

기존 심볼릭 링크는 그대로 두고 `sudo nginx -t && sudo systemctl reload nginx`로 설정을 적용한다.

### 교체 실패 시

새 백엔드가 기동하지 않으면 정적 파일 반영을 멈추고 로그에서 환경변수, DB 마이그레이션, 콘텐츠 버전 오류를 확인한다.

이전 버전이 현재 DB 스키마와 등록된 콘텐츠를 처리할 수 있을 때만 이전 JAR와 정적 파일로 교체 절차를 반복한다.

JAR를 되돌려도 적용한 마이그레이션과 DB에 등록된 과제 버전은 유지된다.
