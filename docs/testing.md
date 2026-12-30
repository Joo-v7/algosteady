# 테스트와 자동 검증

[GitHub Actions](../.github/workflows/ci-cd.yml)는 프론트엔드와 백엔드를 병렬로 검증합니다.

| 실행 시점 | 백엔드 | 프론트엔드 |
| --- | --- | --- |
| `dev` 푸시 | 기본 검증 | 린트, 타입 검사, 테스트, 빌드 |
| `main` 대상 PR, `main` 푸시, 수동 실행 | 기본 검증과 전체 과제의 언어별 채점 | 동일 |

테스트용 PostgreSQL은 Testcontainers가 준비하므로 개발 DB나 Google OAuth 인증 정보가 필요하지 않습니다.

[백엔드 테스트](#백엔드-테스트) · [전체 검증](#전체-검증) · [프론트엔드 검증](#프론트엔드-검증) · [운영 배포](../deploy/README.md)

<br>

## 백엔드 테스트

JDK 21을 준비하고 `backend/`에서 필요한 명령 하나만 실행하세요.

실제로 Docker에서 전체 과제의 코드를 채점하려면 [전체 검증](#전체-검증)을 선택하세요.

| 명령 | 검증 범위 | 준비 사항 |
| --- | --- | --- |
| `./mvnw test` | 단위 테스트, HTTP 요청 검증, 콘텐츠 규격 | JDK 21 |
| `./mvnw verify` | 위 테스트와 PostgreSQL 통합 테스트, 고정 배열 스택의 언어별 예제 실행·제출 API | Docker 실행 |
| `./mvnw verify -Pfull` | 기본 검증, 전체 과제의 언어별 실행 및 제출, 기준 코드와 대표 오답 채점, 실행 제한 및 동시 처리 검증 | Docker와 언어별 실행 이미지 |

<br>

## 전체 검증

저장소 루트에서 시작합니다.

언어별 채점 이미지가 이미 있다면 Dockerfile을 변경한 경우에만 다시 빌드하세요.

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
