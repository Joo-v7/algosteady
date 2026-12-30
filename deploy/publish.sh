#!/usr/bin/env bash
# 두 검증 작업이 끝난 뒤 GitHub Actions의 저장소 루트에서 실행
set -euo pipefail

owner=${GITHUB_REPOSITORY_OWNER,,}
package=${GITHUB_REPOSITORY#*/}
package=${package,,}
prefix="ghcr.io/$owner/$package"
mkdir release

# 새 패키지는 GHCR의 기본 비공개 설정을 사용하고 기존 공개 패키지에는 게시하지 않는다.
for service in backend frontend; do
    status=$(curl --silent --show-error --output "$RUNNER_TEMP/package.json" --write-out '%{http_code}' \
        --header "Authorization: Bearer $GH_TOKEN" \
        "$GITHUB_API_URL/users/$owner/packages/container/$package-$service")
    case "$status" in
        200)
            if ! jq -e '.visibility == "private"' "$RUNNER_TEMP/package.json" > /dev/null; then
                echo "$package-$service 패키지의 Private 설정을 확인하세요." >&2
                exit 1
            fi
            ;;
        404) continue ;;
        *)
            echo "GHCR 패키지 조회 실패 ($service, HTTP $status)" >&2
            exit 1
            ;;
    esac
done

printf '%s' "$GH_TOKEN" | docker login ghcr.io --username "$GITHUB_ACTOR" --password-stdin
trap 'docker logout ghcr.io' EXIT

for service in backend frontend; do
    docker buildx build --push \
        --file "deploy/$service/Dockerfile" \
        --tag "$prefix-$service:sha-$GITHUB_SHA" \
        --label "org.opencontainers.image.source=$GITHUB_SERVER_URL/$GITHUB_REPOSITORY" \
        --label "org.opencontainers.image.revision=$GITHUB_SHA" \
        --metadata-file "$RUNNER_TEMP/$service.json" .
done

# 같은 커밋을 다시 빌드해도 서버는 이번에 게시한 이미지 두 개를 정확히 사용
backend_digest=$(jq -er '."containerimage.digest"' "$RUNNER_TEMP/backend.json")
frontend_digest=$(jq -er '."containerimage.digest"' "$RUNNER_TEMP/frontend.json")
export BACKEND_IMAGE="$prefix-backend@$backend_digest"
export FRONTEND_IMAGE="$prefix-frontend@$frontend_digest"
envsubst '$BACKEND_IMAGE $FRONTEND_IMAGE $GITHUB_SHA' < deploy/compose.yaml > release/compose.yaml
