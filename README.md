<p align="center">
  <img src="frontend/public/algosteady-mark.svg" width="72" alt="">
</p>

<h1 align="center">AlgoSteady</h1>

<p align="center">
  <strong>자료구조와 알고리즘을 직접 구현하고 채점받는 학습 웹 서비스</strong>
</p>

<p align="center">
  <a href="docs/curriculum.md">학습 목록</a> ·
  <a href="#시스템-아키텍처">아키텍처</a> ·
  <a href="#주요-기능">주요 기능</a> ·
  <a href="#주요-설계-결정">설계 결정</a> ·
  <a href="docs/development.md">로컬 실행</a>
</p>

<br>

## 프로젝트 소개

알고리즘을 다시 구현할 때마다 테스트 데이터를 만들고 빈 배열이나 중복 값도 올바르게 처리하는지 확인하는 데 시간이 많이 들었습니다.

AlgoSteady는 과제마다 시작 코드와 테스트 케이스를 제공합니다.

알고리즘의 동작을 단계별로 살펴보고 브라우저에서 함수를 구현하면, 어떤 입력에서 예상과 다른 결과가 나왔는지 확인할 수 있습니다.

| 구분 | 내용 |
| --- | --- |
| 개발 형태 | 개인 프로젝트 · 기획, 학습 콘텐츠 제작, 프론트엔드 및 백엔드 개발 |
| 개발 기간 | 2026.10 ~ 2026.12 |
| 학습 범위 | [14개 분류 · 56개 과제](docs/curriculum.md) |
| 실습 언어 | C17, Python 3.14 |

| 학습하기 · 탐색 범위의 변화 | 실습하기 · 코드 작성과 채점 결과 |
| :---: | :---: |
| [![이진 탐색 단계별 시각화](docs/images/study.png)](docs/images/study.png) | [![Python 코드 편집기와 채점 기준](docs/images/exercise.png)](docs/images/exercise.png) |

<br>

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| 프론트엔드 | React, TypeScript, React Router, Vite, Monaco Editor |
| 백엔드 | Java 21, Spring Boot, Spring Security, Spring Data JPA, Google OAuth 2.0 |
| 데이터베이스 | PostgreSQL 18, Flyway |
| 테스트 | JUnit, Mockito, MockMvc, Testcontainers, `node:test` |
| 코드 실행 및 배포 | Docker, Docker Compose, Nginx |
| CI | GitHub Actions |

<br>

## 시스템 아키텍처

![브라우저에서 Nginx를 거쳐 Spring Boot에 요청하고 PostgreSQL과 Docker를 사용하는 서버 구성](docs/diagrams/architecture.svg)

Nginx는 React 앱의 정적 파일을 제공하고 API와 로그인 요청을 Spring Boot로 전달합니다.

Spring Boot는 과제와 제출 기록을 PostgreSQL에 저장하고, 사용자 코드를 실행할 때 Docker 컨테이너를 생성합니다.

### 코드 실행 및 채점

![예제 실행과 제출이 공용 큐와 스레드 풀을 거쳐 Docker에서 처리되는 과정](docs/diagrams/judging.svg)

| 구분 | 예제 실행 | 제출 |
| --- | --- | --- |
| 이용 조건 | 로그인 없이 가능 | 로그인 필요 |
| 실행 범위 | 선택한 공개 예제 하나 | 해당 과제와 언어의 전체 테스트 |
| 결과 확인 | 실행이 끝나면 같은 요청의 응답으로 결과 반환 (`200 OK`) | 접수 응답(`202 Accepted`)의 `jobId`로 채점 상태 조회 |
| DB 저장 | 없음 | 채점 후 제출 코드와 테스트별 결과 저장 |

### ERD

[![회원, 과제, 제출, 테스트 결과와 일일 학습의 주요 키 및 관계](docs/diagrams/erd.svg)](docs/diagrams/erd.svg)

제출 기록에는 채점에 사용한 과제 버전을, 학습 완료 기록에는 그날의 과제를 처음 통과한 제출 ID를 남깁니다.

[전체 테이블과 컬럼](backend/src/main/resources/db/migration/V1__init.sql) · [테이블별 역할](docs/architecture.md#데이터-모델)

<br>

## 주요 기능

### 오늘의 학습과 학습 목록

- 한국 시간 오전 6시를 기준으로 매일 한 과제 배정
- 분류별 필터링과 과제명 검색

<details>
<summary>학습 목록 화면</summary>

![오늘의 학습과 분류별 과제 목록](docs/images/catalog.png)

</details>

### 학습과 실습

[이진 탐색 · 반복](content/search-binary-iterative/exercise.json) 과제에서는 다음 순서로 학습합니다.

1. **학습** — 배열의 가운데 원소와 찾는 값을 비교할 때마다 탐색 범위가 줄어드는 과정을 살펴봅니다.
2. **구현** — C나 Python으로 `search_binary` 함수를 작성하고 필요하면 기준 코드와 비교합니다.
3. **실행** — 공개 예제에서 `15`를 찾으면 인덱스 `7`을, 배열에 없는 `8`을 찾으면 `-1`을 반환하는지 확인합니다.
4. **제출** — 테스트 케이스 25개를 채점한 뒤 실습 화면에서 8개 기준별로 통과한 테스트 수를 확인합니다.

작성 중인 코드는 과제·버전·언어별로 브라우저에 자동 저장됩니다.

### 제출 기록과 마이페이지

- 과제와 언어별로 이전에 제출한 코드 조회
- 제출 상세에서 테스트별 입력, 기대 출력, 실제 출력 비교
- 연속·누적 학습 일수와 연간 달력 확인
- 완료한 날짜를 선택해 해당 과제를 처음 통과한 코드 조회

<details>
<summary>제출 기록과 마이페이지 화면</summary>

![과제별 제출 기록과 통과한 채점 기준 수](docs/images/submission.png)

![학습 현황과 연간 학습 달력](docs/images/mypage.png)

</details>

<br>

## 주요 설계 결정

### 예제 실행과 제출이 공유하는 큐와 스레드 풀

처음에는 PostgreSQL에 예제 실행과 제출을 모두 기록하고 대기 중인 요청을 접수 순서대로 조회했습니다.

예제 실행 기록을 남기지 않고 채점이 끝난 제출만 저장하기 위해 [인메모리 큐와 스레드 풀](backend/src/main/java/com/algosteady/judging/runner/service/ExecutionPool.java)로 전환했습니다.

예제 실행과 제출이 두 개의 worker thread를 공유하므로 기본 설정에서도 제출 두 건을 동시에 채점할 수 있습니다.

최대 20건이 큐에서 대기할 수 있으며, 백엔드를 재시작하면 저장 전 작업이 유실될 수 있습니다.

### 사용자 코드 실행 환경 격리

같은 서버에서 운영하는 다른 프로젝트의 컨테이너에 접근하지 않도록 백엔드에는 [AlgoSteady 전용 Rootless Docker 데몬](deploy/README.md#구성)의 소켓만 연결합니다.

사용자 코드는 요청마다 [별도의 컨테이너](backend/src/main/java/com/algosteady/judging/runner/infrastructure/DockerExecutionSession.java)에서 실행하고, 외부 네트워크 접근을 차단합니다.

무한 루프나 과도한 메모리 사용에 대비해 [테스트별 실행 시간과 컨테이너별 리소스 한도](backend/src/main/resources/application.properties)를 설정했습니다.

### 채점과 DB 트랜잭션 분리

컴파일과 테스트가 끝날 때까지 DB 커넥션을 점유하지 않도록 과제 조회와 [채점 결과 저장](backend/src/main/java/com/algosteady/judging/service/GradingStore.java)을 별도 트랜잭션으로 분리했습니다.

오늘의 과제를 처음 통과하면 제출 코드와 테스트 결과, 학습 완료 기록을 한 트랜잭션에 저장해 일부만 반영되는 일을 막습니다.

### 제출 당시의 채점 기준 보존

테스트 케이스가 바뀐 뒤에도 과거 제출이 어떤 기준으로 채점됐는지 확인할 수 있도록 [과제와 테스트를 버전별로 관리](docs/content.md#등록버전-관리)합니다.

각 제출은 채점에 사용한 과제 ID와 버전을 참조하며, 같은 버전에 다른 채점 기준을 등록하려 하면 서버 시작을 중단합니다.

<br>

## 관련 문서

[프로젝트 구조 및 설계](docs/architecture.md) · [API 명세](docs/api.md) · [콘텐츠 작성 규격](docs/content.md) · [로컬 실행 및 테스트](docs/development.md) · [서버 배포](deploy/README.md)
