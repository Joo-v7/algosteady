# 과제 작성과 채점 규칙

처음 과제를 추가할 때는 [이진 탐색 · 반복](../content/search-binary-iterative/)의 파일 구성을 참고한다.

기존 과제를 수정한다면 먼저 [버전을 올려야 하는 변경인지](#변경-유형별-처리) 확인한다.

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
| `reference.*` | 학습 화면에서 공개하며 해당 언어의 전체 테스트를 통과하는 기준 코드 |
| `harness.*` | 테스트 입력 해석, 사용자 함수 호출, 결과 출력 |
| `tests.json` | 입력·기대 결과·연결 기준·공개 예제 여부 |

<br>

## 실습 추가 절차

1. [학습 목록](curriculum.md)에서 새 과제가 들어갈 분류와 순서를 정한다.
2. `exercise.json`에 학습 단계, 함수의 입력과 반환값, 채점 기준을 작성한다.
3. 언어별로 시작 코드, 기준 코드, 함수를 호출할 코드와 테스트를 추가한다.
4. 각 채점 기준에 테스트를 연결하고 언어마다 예제 한 개 이상을 공개한다.
5. 새 시각화가 필요하면 프론트엔드에 타입과 화면을 추가한다.
6. 학습 목록에 과제 링크를 넣고 분류 안에서 `displayOrder`를 1부터 순서대로 매긴다.

<br>

### 시작 코드와 기준 코드

시작 코드에는 학습자가 그대로 사용할 타입과 구현할 함수의 선언을 남긴다.

기준 코드는 해당 언어의 모든 테스트를 통과해야 한다.

풀이 설명은 `learning`에, 함수가 지켜야 할 조건은 `contract`에 적는다.

기준 코드에서는 설명 주석을 생략하고 초기화, 탐색, 결과 처리처럼 단계가 바뀌는 곳에 빈 줄을 둔다.

[이진 탐색 기준 코드](../content/search-binary-iterative/python/reference.py)에서는 탐색이 끝난 뒤의 `return -1`을 반복문과 한 줄 띄웠다.

<br>

### 검증 범위

[ExerciseContentSource](../backend/src/test/java/com/algosteady/support/ExerciseContentSource.java)가 과제 파일에서 테스트할 ID와 버전을 읽는다.

목록 테스트에서는 `docs/curriculum.md`의 링크 순서와 과제별 `displayOrder`가 일치해야 한다.

| 검증 | 참고 파일 |
| --- | --- |
| 콘텐츠 등록·조회·공개 범위 | [ExerciseContentTests.java](../backend/src/test/java/com/algosteady/exercise/ExerciseContentTests.java) |
| API 바인딩·DB 저장 | [JudgingApiPostgresTests.java](../backend/src/test/java/com/algosteady/judging/JudgingApiPostgresTests.java) |
| 언어별 실제 실행 | [ExerciseContentDockerTests.java](../backend/src/test/java/com/algosteady/judging/runner/service/ExerciseContentDockerTests.java) |

JDK 21과 Docker를 준비하고 `backend/`에서 검증 범위에 맞는 명령을 실행한다.

| 명령 | 예제 실행·제출 API | 기준 코드 실행 |
| --- | --- | --- |
| `./mvnw verify` | 고정 배열 스택의 언어별 요청 | 제외 |
| `./mvnw verify -Pfull` | 모든 과제의 언어별 요청 | 모든 기준 코드 |

새 과제를 직접 채점하려면 [언어별 이미지를 빌드한 뒤 전체 검증](development.md#전체-검증)을 실행한다.

마지막으로 브라우저에서 [예제 실행부터 제출 기록 조회까지](development.md#5-동작-확인) 확인한다.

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

<br>

### 공통 정의와 언어별 차이

개념과 시각화 단계는 공유하되 함수나 메모리 관리 방식이 다른 부분은 언어별로 정의한다.

| 구분 | 작성 방법 |
| --- | --- |
| 공통 설명과 함수 규격 | 과제별 함수·상태 필드·수치를 `learning`과 `contract`에 정의 |
| 언어별 설명과 함수 규격 | `languages.<언어>.learning`과 `languages.<언어>.contract`에 달라지는 필드만 지정 |
| 목록 형태의 필드 | 항목을 개별 수정하지 않고 목록 전체를 교체 |
| 언어별 채점 기준 | 공통 기준이 맞지 않으면 `languages.<언어>.criteria`로 대체 |

학습 단계는 하나 이상 필요하며 등록 시 시각화에 필요한 필드, 인덱스, 연결 구조를 검증한다.

<br>

### 언어별 실행 파일

| 언어 | `standard` | 테스트 실행 시 사용자 코드 연결 |
| --- | --- | --- |
| C | `c17` | `harness.c`에서 `#include "submission.c"`로 포함 |
| Python | `python3.14` | `harness.py`에서 `/input/submission.py`를 불러와 실행 |

`starter`, `reference`, `harness`, `tests`에는 `exercise.json`을 기준으로 한 상대 경로를 지정한다.

<br>

## 테스트 규격

[이진 탐색 테스트](../content/search-binary-iterative/python/tests.json) 중 배열에 원소가 하나인 경우를 살펴보자.

```json
{
  "id": "single-found",
  "criterionId": "single",
  "public": false,
  "description": "원소 한 개의 일치",
  "input": "LOAD 1 7\nSEARCH 7 0 0\n",
  "expected": {
    "stdout": "SEARCH 0\n",
    "exitCode": 0,
    "stderrRequired": false
  }
}
```

`LOAD 1 7`은 배열에 원소 `7` 하나를 넣고, `SEARCH 7 0 0`은 인덱스 0에서 값 `7`을 찾는다.

호출 코드는 반환값이 올바른지 검사한 뒤 `SEARCH 0`을 출력한다.

`public`이 `false`이므로 이 테스트는 제출할 때만 실행한다.

| 항목 | 내용 |
| --- | --- |
| `id`, `criterionId` | 테스트 ID와 연결된 채점 기준 ID |
| `public` | 공개 예제 여부 |
| `description`, `input` | 검사 목적과 표준 입력 |
| `expected.stdout` | 기대 표준 출력 |
| `expected.exitCode` | 기대 종료 코드 |
| `expected.stderrRequired` | 공백이 아닌 오류 출력이 필요한지 여부 |

<br>

### 채점 기준

공개 예제와 제출은 같은 규칙으로 판정한다.

한 채점 기준에 테스트가 여러 개라면 모두 통과해야 그 기준을 통과한다.

[TestVerdict](../backend/src/main/java/com/algosteady/judging/domain/TestVerdict.java)는 다음 네 조건을 모두 만족한 테스트만 통과로 판정한다.

| 검사 항목 | 통과 조건 |
| --- | --- |
| 실행 상태 | 개별 테스트 상태가 `COMPLETED` |
| 표준 출력 | 줄바꿈 형식을 통일하고 양쪽 출력 끝에서 줄바꿈을 최대 한 개씩 제거한 뒤 문자열이 일치 |
| 종료 코드 | 실제 종료 코드가 `expected.exitCode`와 일치 |
| 오류 출력 | `expected.stderrRequired`가 `true`이면 공백 외 문자가 있고, `false`이면 비어 있거나 공백만 존재 |

기대 출력이 `42`라면 `42\n`은 통과하지만 `42 `나 `42\n\n`은 실패한다.

테스트를 작성할 때는 정상 입력 외에도 경계값, 잘못된 입력, 같은 함수를 여러 번 호출하는 경우를 확인한다.

출력은 UTF-8 텍스트로 비교한다.

실행기가 NUL 문자와 잘못된 UTF-8 바이트를 `?`로 바꾸므로 바이너리 출력은 정확히 비교할 수 없다.

<br>

## 등록·버전 관리

<br>

### 서버 시작 시 처리 순서

1. Maven이 JAR에 포함한 콘텐츠 파일을 읽고 실습 폴더를 기준으로 `languages`의 상대 경로를 확인한다.
2. 검증을 마친 새 버전의 내용을 `exercise_content`에 JSONB 스냅샷으로 저장한다.
3. 분류 내 표시 순서인 `displayOrder`를 `exercise_content.display_order`에 반영한다.

<br>

### 요청별 콘텐츠 버전

| 요청 | 사용하는 버전 |
| --- | --- |
| 목록·학습 상세 | 과제별 등록 ID가 가장 큰 버전 |
| 예제 실행·제출 | 화면에서 선택한 버전 |
| 제출 기록 조회 | 채점 당시 버전 |

<br>

### 변경 유형별 처리

| 변경 내용 | 처리 방법 |
| --- | --- |
| 설명·학습 내용·코드·테스트·채점 기준 | 콘텐츠 버전을 올리고 JAR를 다시 빌드 |
| 같은 버전에 다른 내용 등록 시도 | 기존 스냅샷을 보존하고 서버 시작 중단 |
| `displayOrder`만 변경 | 채점 스냅샷에서 제외하므로 버전을 유지하고 표시 순서만 갱신 |

<br>

### 기존 DB와 내용이 다를 때

시작 로그에 **`등록된 콘텐츠와 다릅니다`**가 나오면 같은 버전의 과제가 DB와 JAR에 서로 다른 내용으로 들어 있다.

시작 코드, 기준 코드, 호출 코드는 주석과 빈 줄까지 비교한다.

1. 시작 로그에서 과제 ID와 버전을 확인한다.
2. `exercise_content`에 저장된 내용과 JAR에 포함된 파일을 대조한다.
3. 동작이나 판정 기준이 바뀌었다면 새 콘텐츠 버전을 등록한다.

배포 준비 중 같은 버전의 서식만 바꿨다면 [재배포 전 확인 절차](../deploy/README.md#재배포)를 따른다.

콘텐츠 버전은 Flyway 스키마 버전과 별개이므로 이미 적용한 SQL은 수정하지 않는다.

<br>

## 관리 기준

| 대상 | 관리 위치 |
| --- | --- |
| 학습 설명·실습 규격·코드·테스트·채점 기준 | 콘텐츠 파일에서 편집하고 버전별로 DB 등록 |
| 분류 이름·표시 순서 | `exercise_category` |
| 분류 내 실습 표시 순서 | 콘텐츠의 `displayOrder` → `exercise_content.display_order` |
| 목록 분류와 콘텐츠 `category`의 연결 | `exercise_category_mapping` |
| 화면 배치·시각화 방식 | React 컴포넌트·CSS |

학습 목록은 분류 표시 순서, 과제 표시 순서, 과제 ID 순으로 정렬한다.

- 분류 추가·변경 시 Flyway 마이그레이션으로 반영
- 콘텐츠의 `category`에 새 코드를 추가할 때 학습 화면과 등록 검증에서도 해당 코드를 지원하는지 확인
