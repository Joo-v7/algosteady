<p align="center">
  <img src="frontend/public/algosteady-mark.svg" width="72" alt="">
</p>

<h1 align="center">AlgoSteady</h1>

<p align="center">
  <strong>자료구조와 알고리즘을 직접 구현하고 채점받는 학습 웹 서비스</strong>
</p>

<p align="center">
  <a href="docs/curriculum.md">학습 목록</a> ·
  <a href="#주요-기능">주요 기능</a> ·
  <a href="#시스템-아키텍처">아키텍처</a> ·
  <a href="#주요-설계-결정">설계 결정</a> ·
  <a href="#cicd">CI/CD</a>
</p>

<br>

## 프로젝트 소개

AlgoSteady에서는 자료구조와 알고리즘을 단계별로 살펴보고 브라우저에서 직접 구현한 코드를 채점받을 수 있습니다.

알고리즘을 복습할 때마다 빈 배열이나 중복 값 같은 경계 조건을 테스트하려고 코드를 새로 작성했었습니다.

매번 같은 테스트를 작성하는 게 번거로워서 과제마다 시작 코드와 테스트를 미리 준비해 뒀습니다.

| 학습하기 · 탐색 범위의 변화 | 실습하기 · 코드 작성과 채점 결과 |
| :---: | :---: |
| [![이진 탐색 단계별 시각화](docs/images/study.png)](docs/images/study.png) | [![코드 편집기와 언어별 채점 기준](docs/images/exercise.png)](docs/images/exercise.png) |

<br>

## 주요 기능

### 예제는 통과했는데 제출하면 왜 틀릴까요?

[이진 탐색 · 반복](content/search-binary-iterative/exercise.json)에서 기준 코드의 반복 조건을 `low <= high`에서 `low < high`로 바꿔 봅니다.

**실행**을 누르면 공개 예제는 여전히 통과합니다.

| 입력 배열 | 찾는 값 | 기대한 인덱스 | 바꾼 코드의 반환값 |
| --- | --- | --- | --- |
| `[1, 3, 5, 7, 9, 11, 13, 15, 17]` | `15` | `7` | `7` |
| 같은 배열 | `8` | `-1` | `-1` |

로그인하고 **제출**을 누르면 원소가 하나인 배열을 포함해 테스트 25개를 실행합니다.

이때 **`[7]`에서 `7`을 찾는 테스트는 실패합니다.**

처음부터 `low`와 `high`가 모두 `0`이라 반복문에 들어가지 못하고 `-1`을 반환하기 때문입니다.

제출 상세에서 실패한 테스트의 입력과 기대 출력, 실제 출력을 비교할 수 있습니다.

<br>

### 오늘의 학습과 학습 목록

매일 한국 시간 오전 6시에 오늘의 과제를 배정합니다.

풀고 싶은 문제가 따로 있다면 [학습 목록](docs/curriculum.md)에서 분류를 선택하거나 과제명을 검색하세요.

<details>
<summary>학습 목록 화면</summary>

![오늘의 학습과 분류별 과제 목록](docs/images/catalog.png)

</details>

<br>

### 언어별 풀이와 제출 기록

제목 옆에서 언어를 바꿔도 보고 있던 학습 단계는 그대로입니다.

작성 중인 코드는 브라우저에 과제·버전·언어별로 저장됩니다.

제출 기록에서 언어를 선택하면 그 언어로 작성한 풀이만 모아 볼 수 있습니다.

<br>

### 마이페이지

오늘의 과제를 풀지 않았어도 다른 문제를 하나 해결했다면 연속 학습은 이어집니다.

| 오늘 한 일 | 오늘의 학습 | 학습 달력 | 학습 일수 |
| --- | --- | --- | --- |
| 지정 과제 해결 | 완료 | 초록색 | 1일 |
| 다른 과제만 해결 | 미완료 | 초록색 | 1일 |
| 제출했지만 정답 없음 | 미완료 | 노란색 | 0일 |

달력에서 색이 있는 날짜를 누르면 그날 제출한 정답과 오답을 모두 볼 수 있습니다.

같은 문제를 여러 언어로 풀어도 해결한 문제 수는 한 번만 늘어납니다.

<details>
<summary>제출 기록과 마이페이지 화면</summary>

![과제별 제출 기록과 통과한 채점 기준 수](docs/images/submission.png)

![학습 현황과 연간 학습 달력, 선택한 날짜의 제출 기록](docs/images/mypage.png)

</details>

<br>

## 프로젝트 정보

| 구분 | 내용 |
| --- | --- |
| 개발 형태 | 개인 프로젝트 · 기획, 학습 콘텐츠 제작, 프론트엔드 및 백엔드 개발 |
| 개발 기간 | 2026.10 ~ 2026.12 |
| 학습 범위 | [14개 분류 · 56개 과제](docs/curriculum.md) |
| 실습 언어 | [C17, Python 3.14](docs/content.md#언어별-실행-파일) |

<br>

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| 프론트엔드 | React, TypeScript, React Router, Vite, Monaco Editor |
| 백엔드 | Java 21, Spring Boot, Spring Security, Spring Data JPA, Google OAuth 2.0 |
| 데이터베이스 | PostgreSQL 18, Flyway |
| 테스트 | JUnit, Mockito, MockMvc, Testcontainers, `node:test` |
| 코드 실행 및 배포 | Docker, Docker Compose, Nginx |
| CI/CD | [GitHub Actions](.github/workflows/ci-cd.yml), GitHub Container Registry (GHCR) |

<br>

## 시스템 아키텍처

![브라우저에서 Nginx를 거쳐 Spring Boot에 요청하고 PostgreSQL과 Docker를 사용하는 서버 구성](docs/diagrams/architecture.svg)

호스트 Nginx가 HTTPS 연결을 처리하고 도메인에 따라 요청을 각 프로젝트로 보냅니다.

AlgoSteady의 프론트엔드 컨테이너는 React 화면을 제공하고 API와 로그인 요청을 Spring Boot로 전달합니다.

Spring Boot는 과제와 제출 기록을 PostgreSQL에 저장하고, 사용자 코드를 실행할 때 Docker 컨테이너를 생성합니다.

<br>

### 코드 실행 및 채점

![예제 실행과 제출이 공용 큐와 스레드 풀을 거쳐 Docker에서 처리되는 과정](docs/diagrams/judging.svg)

| 구분 | 예제 실행 | 제출 |
| --- | --- | --- |
| 이용 조건 | 로그인 없이 가능 | 로그인 필요 |
| 실행 범위 | 선택한 공개 예제 하나 | 해당 과제와 언어의 전체 테스트 |
| 결과 확인 | 실행이 끝나면 같은 요청의 응답으로 결과 반환 (`200 OK`) | 접수 응답(`202 Accepted`)의 `jobId`로 채점 상태 조회 |
| DB 저장 | 없음 | 채점 후 제출 코드와 테스트별 결과 저장 |

<br>

### ERD

[![회원, 과제, 제출, 테스트 결과와 일일 학습의 주요 키 및 관계](docs/diagrams/erd.svg)](docs/diagrams/erd.svg)

- **제출 기록** — 채점에 사용한 과제 ID와 버전 보관
- **오늘의 학습 완료 기록** — 지정 과제를 처음 통과한 제출 ID 보관

[전체 테이블과 컬럼](backend/src/main/resources/db/migration/V1__init.sql) · [테이블별 역할](docs/architecture.md#데이터-모델)

<br>

## 주요 설계 결정

### 예제 실행과 제출이 큐를 공유하는 이유

예제를 실행할 때도, 제출한 코드를 채점할 때도 Docker 컨테이너가 하나씩 필요합니다.

두 요청을 [같은 스레드 풀](backend/src/main/java/com/algosteady/judging/runner/service/ExecutionPool.java)에서 처리해 동시에 실행되는 컨테이너 수를 제한했습니다.

기본 설정은 동시 실행 2건, 대기 20건입니다.

처음에는 PostgreSQL에 두 요청을 모두 기록했지만, 지금은 메모리에서 대기 순서를 관리하고 채점이 끝난 제출만 저장합니다.

이 때문에 서버를 재시작하면 아직 저장하지 않은 작업이 사라질 수 있습니다.

<br>

### 사용자 코드 실행 환경 격리

다른 프로젝트의 컨테이너에 접근하지 않도록 백엔드에는 [전용 Rootless Docker 데몬](deploy/README.md#구성)의 소켓만 연결합니다.

사용자 코드는 외부 통신을 차단한 [별도 컨테이너](backend/src/main/java/com/algosteady/judging/runner/infrastructure/DockerExecutionSession.java)에서 실행합니다.

무한 루프에 빠지더라도 다음 제출을 채점할 수 있도록 [테스트당 실행 시간을 2초](backend/src/main/resources/application.properties)로 제한했습니다.

<br>

### 채점과 DB 트랜잭션 분리

테스트가 끝날 때까지 DB 연결을 잡아 두면 다른 요청이 기다려야 할 수 있습니다.

과제 조회와 [채점 결과 저장](backend/src/main/java/com/algosteady/judging/service/GradingStore.java)을 별도 트랜잭션으로 나누고, 코드를 실행하기 전에 DB 연결을 반환합니다.

오늘의 과제를 처음 통과하면 제출 코드와 테스트 결과, 학습 완료 기록을 한 트랜잭션에 저장합니다.

<br>

### 제출 당시의 채점 기준 보존

과제에 테스트를 추가해도 이전 제출의 결과와 판정 근거는 그대로 남아야 합니다.

각 제출에 [채점 당시의 과제 버전](docs/content.md#등록버전-관리)을 연결해 당시의 테스트와 결과를 함께 조회합니다.

<br>

## CI/CD

[GitHub Actions](.github/workflows/ci-cd.yml)에서 프론트엔드와 백엔드를 병렬로 검증합니다.

| 실행 시점 | 검증 범위 | 운영 배포 |
| --- | --- | --- |
| `dev` 푸시 | 프론트엔드와 백엔드 기본 검증 | 없음 |
| `main` 대상 PR 또는 `main` 푸시 | 전체 과제의 언어별 채점까지 검증 | 없음 |
| 수동 실행 | 전체 검증 | `main`에서 **Deploy to production**을 선택한 경우에만 진행 |

배포할 때는 검증을 통과한 커밋으로 두 이미지를 빌드해 GitHub Container Registry(GHCR)에 게시합니다.

서버는 각 이미지의 다이제스트로 배포할 버전을 지정해 프론트엔드와 백엔드만 교체합니다.

[검증 항목](docs/testing.md) · [이미지 배포와 복구](deploy/README.md)

<br>

## 관련 문서

[프로젝트 구조 및 설계](docs/architecture.md) · [API 명세](docs/api.md) · [과제 작성과 채점 규칙](docs/content.md) · [학습 목록](docs/curriculum.md)
