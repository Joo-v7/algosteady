# 콘텐츠 규격

새 과제를 추가하거나 기존 과제의 설명·코드·채점 기준을 바꿀 때 참고하는 문서다.

[파일 구성](#파일-구성) · [실습 추가 절차](#실습-추가-절차) · [메타데이터](#메타데이터) · [테스트 규격](#테스트-규격) · [등록·버전 관리](#등록버전-관리) · [관리 기준](#관리-기준)

<br>

## 파일 구성

`content/`에서 과제마다 공통 설명과 실습 규격을 한 번만 정의하고, 언어별 코드와 테스트는 하위 폴더로 나눈다.

```text
content/<실습-id>/
├── exercise.json
└── <언어>/
    ├── starter.*
    ├── reference.*
    ├── harness.*
    └── tests.json
```

| 파일 | 역할 |
| --- | --- |
| `exercise.json` | 제목·설명·분류·학습 단계·실습 규격·채점 기준·언어별 파일 경로 |
| `starter.*` | 사용자에게 제공하는 타입·함수 선언 |
| `reference.*` | 전체 테스트를 통과하는 기준 코드 |
| `harness.*` | 테스트 입력 해석, 사용자 함수 호출, 결과 출력 |
| `tests.json` | 입력·기대 결과·연결 기준·공개 예제 여부 |

<br>

## 실습 추가 절차

1. [학습 목록](curriculum.md)에서 분류를 정하고 함수의 입력과 동작을 정의한다.
2. [이진 탐색 · 반복](../content/search-binary-iterative/)을 참고해 공통 설명과 언어별 파일을 작성한다.
3. 언어마다 공개 예제를 하나 이상 두고 모든 채점 기준에 테스트를 연결한다.
4. 새 시각화가 필요하면 프론트엔드 타입과 화면을 추가한다.
5. 학습 목록에 과제 링크를 추가하고 해당 분류의 순서와 `displayOrder`를 1부터 맞춘다.
6. 아래 테스트로 목록 순서와 채점 결과를 검증한 뒤 브라우저에서 학습, 예제 실행, 제출, 기록 조회를 확인한다.

### 검증 범위

[ExerciseContentSource](../backend/src/test/java/com/algosteady/support/ExerciseContentSource.java)는 과제 파일에서 테스트 대상과 버전을 수집하고, 목록 테스트는 `docs/curriculum.md`의 링크 순서와 대조한다.

| 검증 | 참고 파일 |
| --- | --- |
| 콘텐츠 등록·조회·공개 범위 | [ExerciseContentTests.java](../backend/src/test/java/com/algosteady/exercise/ExerciseContentTests.java) |
| API 바인딩·DB 저장 | [JudgingApiPostgresTests.java](../backend/src/test/java/com/algosteady/judging/JudgingApiPostgresTests.java) |
| 언어별 실제 실행 | [ExerciseContentDockerTests.java](../backend/src/test/java/com/algosteady/judging/runner/service/ExerciseContentDockerTests.java) |

`backend/`에서 검증 범위에 맞는 명령을 실행한다.

기본 검증에는 Docker와 JDK 21이 필요하며, 전체 검증을 실행할 때만 [C·Python 이미지](development.md#전체-검증)를 미리 빌드한다.

| 명령 | 예제 결과 반환·제출 저장 검증 | 기준 코드 실행 |
| --- | --- | --- |
| `./mvnw verify` | 고정 배열 스택의 C·Python 요청 | 제외 |
| `./mvnw verify -Pfull` | 새 과제를 포함한 모든 과제의 지원 언어별 요청 | 전체 과제·언어 |

<br>

## 메타데이터

| 항목 | 내용 |
| --- | --- |
| `id`, `version` | 실습 ID와 콘텐츠 버전 |
| `displayOrder` | 분류 내 실습 표시 순서 |
| `title`, `description`, `category`, `kind` | 제목·설명·분류·유형 |
| `learning` | 개념·구조·연산 과정과 시각화 상태 |
| `contract` | 타입·함수·입력 범위·정상 및 오류 동작 |
| `prerequisites` | 선행 실습 ID |
| `criteria` | 채점 기준 ID·제목·설명 |
| `languages` | 언어별 표준·시작 코드·기준 코드·호출 코드·테스트 경로 |

### 공통 정의와 언어별 차이

개념과 시각화 단계는 공유하되 함수나 메모리 관리 방식이 다른 부분은 언어별로 정의한다.

| 구분 | 작성 방법 |
| --- | --- |
| 공통 설명과 함수 규격 | 과제별 함수·상태 필드·수치를 `learning`과 `contract`에 정의 |
| 언어별 설명과 함수 규격 | `languages.<언어>.learning`과 `languages.<언어>.contract`에 달라지는 필드만 지정 |
| 목록 형태의 필드 | 항목을 개별 수정하지 않고 목록 전체를 교체 |
| 언어별 채점 기준 | 공통 기준이 맞지 않으면 `languages.<언어>.criteria`로 대체 |

학습 단계는 하나 이상 필요하며 등록 시 시각화에 필요한 필드, 인덱스, 연결 구조를 검증한다.

### 언어별 실행 파일

| 언어 | `standard` | 테스트 실행 시 사용자 코드 연결 |
| --- | --- | --- |
| C | `c17` | `harness.c`에서 `#include "submission.c"`로 포함 |
| Python | `python3.14` | `harness.py`에서 `/input/submission.py`를 불러와 실행 |

`starter`, `reference`, `harness`, `tests`에는 `exercise.json`을 기준으로 한 상대 경로를 지정한다.

<br>

## 테스트 규격

| 항목 | 내용 |
| --- | --- |
| `id`, `criterionId` | 테스트 ID와 연결된 채점 기준 ID |
| `public` | 공개 예제 여부 |
| `description`, `input` | 검사 목적과 표준 입력 |
| `expected.stdout` | 기대 표준 출력 |
| `expected.exitCode` | 기대 종료 코드 |
| `expected.stderrRequired` | 공백이 아닌 오류 출력이 필요한지 여부 |

### 채점 기준

테스트는 UTF-8 텍스트 출력을 기준으로 작성한다.

Docker Runner는 출력에 포함된 NUL 문자(`U+0000`)와 잘못된 UTF-8 바이트를 물음표(`?`)로 바꾸므로 바이너리 출력을 비교하는 과제에는 적합하지 않다.

공개 예제 실행은 선택한 예제 하나만 검사하고, 제출은 해당 언어의 전체 테스트를 실행한다.

[TestVerdict](../backend/src/main/java/com/algosteady/judging/domain/TestVerdict.java)는 다음 네 조건을 모두 만족한 테스트만 통과로 판정한다.

| 검사 항목 | 통과 조건 |
| --- | --- |
| 실행 상태 | 개별 테스트 상태가 `COMPLETED` |
| 표준 출력 | 줄바꿈 형식을 통일하고 양쪽 출력 끝에서 줄바꿈을 최대 한 개씩 제거한 뒤 문자열이 일치 |
| 종료 코드 | 실제 종료 코드가 `expected.exitCode`와 일치 |
| 오류 출력 | `expected.stderrRequired`가 `true`이면 공백 외 문자가 있고, `false`이면 비어 있거나 공백만 존재 |

예를 들어 `"42"`와 `"42\n"`은 같은 출력이지만, 끝에 공백이 있는 `"42 "`는 다른 출력이다.

- **테스트 범위** — 정상 입력, 경계값, 오류 상황, 반복 사용
- **기준별 통과 조건** — 해당 기준에 연결된 모든 테스트 통과

<br>

## 등록·버전 관리

### 서버 시작 시 처리 순서

1. Maven이 JAR에 포함한 콘텐츠 파일을 읽고 실습 폴더를 기준으로 `languages`의 상대 경로를 확인한다.
2. 검증을 마친 새 버전의 내용을 `exercise_content`에 JSONB 스냅샷으로 저장한다.
3. 분류 내 표시 순서인 `displayOrder`를 `exercise_content.display_order`에 반영한다.

목록과 학습 상세에는 과제별로 가장 최근에 등록한 스냅샷을 사용한다.

예제 실행과 제출에는 화면에서 선택한 버전을, 제출 기록 조회에는 채점 당시의 버전을 사용한다.

### 변경 유형별 처리

| 변경 내용 | 처리 방법 |
| --- | --- |
| 설명·학습 내용·코드·테스트·채점 기준 | 콘텐츠 버전을 올리고 JAR를 다시 빌드 |
| 같은 버전에 다른 내용 등록 시도 | 기존 스냅샷을 보존하고 서버 시작 중단 |
| `displayOrder`만 변경 | 채점 스냅샷에서 제외하므로 버전을 유지하고 표시 순서만 갱신 |

<br>

## 관리 기준

| 대상 | 관리 위치 |
| --- | --- |
| 학습 설명·실습 규격·코드·테스트·채점 기준 | 콘텐츠 파일에서 편집하고 버전별로 DB 등록 |
| 분류 이름·표시 순서 | `exercise_category` |
| 분류 내 실습 표시 순서 | 콘텐츠의 `displayOrder` → `exercise_content.display_order` |
| 목록 분류와 콘텐츠 `category`의 연결 | `exercise_category_mapping` |
| 화면 배치·시각화 방식 | React 컴포넌트·CSS |

목록 정렬 순서는 분류 표시 순서 → 실습 표시 순서 → 실습 ID 순이다.

- 분류 추가·변경 시 Flyway 마이그레이션으로 반영
- 콘텐츠의 `category`에 새 코드를 추가할 때 학습 화면과 등록 검증에서도 해당 코드를 지원하는지 확인
