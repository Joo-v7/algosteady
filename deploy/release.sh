#!/usr/bin/env bash
# GitHub Actions가 전송한 릴리스 디렉터리에서 algosteady 계정으로 실행
set -euo pipefail
umask 077

release=$PWD
cd /home/algosteady/app

# 운영 계정의 데몬과 기존 채점 환경 확인
export DOCKER_HOST="unix:///run/user/$(id -u)/docker.sock"
docker info --format '{{json .SecurityOptions}}' | grep -q rootless
sha256sum --check --quiet "$release/runners.sha256"
docker image inspect algosteady-runner-c:14.4.0 algosteady-runner-python:3.14.10 > /dev/null

# 새 설정도 앱 루트의 .env와 기존 볼륨, 로그 경로를 사용
candidate=(docker compose --project-directory "$PWD" --env-file .env -f "$release/compose.yaml")
"${candidate[@]}" config --quiet

# 기존 프론트엔드가 아닌 다른 프로세스가 포트를 사용 중이면 교체 중단
listener=$(ss -H -ltn 'sport = :18080')
if [[ -n "$listener" ]] && [[ "$(docker compose port frontend 8080 2>/dev/null || true)" != "127.0.0.1:18080" ]]; then
    echo "호스트 포트 18080이 이미 사용 중입니다." >&2
    exit 1
fi
"${candidate[@]}" pull backend frontend

first_install=false
if [[ -f compose.yaml ]]; then
    # 운영 중인 DB와 설정을 백업하고 덤프 목록을 읽을 수 있는지 확인
    backup="$release/backup"
    mkdir "$backup"
    cp compose.yaml "$backup/"
    docker compose exec -T postgres sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$backup/postgres.dump"
    docker compose exec -T postgres pg_restore --list < "$backup/postgres.dump" > /dev/null
    echo "백업 위치: $backup"
else
    # 기존 서버에서 설정만 누락된 경우 새 설치로 처리하지 않는다.
    if [[ -f app.jar ]] || docker volume inspect algosteady_postgres_data > /dev/null 2>&1; then
        echo "기존 서버의 compose.yaml을 먼저 복원하세요." >&2
        exit 1
    fi
    first_install=true
fi

# 첫 기동에 실패해도 DB를 생성한 설정을 찾을 수 있도록 먼저 저장
cp "$release/compose.yaml" compose.yaml.new
mv compose.yaml.new compose.yaml
if [[ "$first_install" == true ]]; then
    docker compose up -d --wait postgres
fi
docker compose up -d --no-deps --pull never backend frontend

# 프론트엔드의 정적 파일과 내부 프록시를 통한 학습 목록 응답을 함께 확인
for attempt in {1..18}; do
    api=$(curl -s --max-time 5 -o /dev/null -w '%{http_code}:%{content_type}' \
        http://127.0.0.1:18080/api/exercises) || api=unavailable
    if [[ "$api" == 200:application/json* ]] &&
       curl -fsS --max-time 5 http://127.0.0.1:18080/index.html | grep 'id="root"' > /dev/null; then
        echo "배포 완료: $release"
        exit 0
    fi
    sleep 5
done
echo "화면 또는 학습 목록 응답 확인 실패. 컨테이너 로그와 DB 호환성을 확인하세요." >&2
exit 1
