# 손해보험 자금세탁방지 시스템 프로토타입

손해보험사 자금세탁방지 업무 API의 프로토타입입니다. 웹 프로토타입의 탐지 기준 9개, 고객확인, 결재, 고액현금거래 합산을 서버로 옮겼습니다.
Java 21, Spring Boot 4.1.4, JPA, Flyway, PostgreSQL을 씁니다.

## 실행

```bash
export DB_PASSWORD=원하는_DB_비밀번호
export AML_ADMIN_PASSWORD=12자_이상_관리자_비밀번호
docker compose up -d
./gradlew test             # 먼저 돌려서 통과하는지 확인
./gradlew :app:bootRun
```

Windows PowerShell에서는 `$env:DB_PASSWORD="..."`로 넣고 `.\gradlew.bat`을 씁니다.
첫 실행 때 `admin` 계정이 생깁니다. `samples.http`를 IntelliJ에서 위에서부터 실행하면 등록부터 보고 완료까지 따라갈 수 있습니다.

## 구조

| 위치 | 내용 |
| --- | --- |
| `core` | 업무 규칙. Spring과 DB를 쓰지 않는 순수 Java |
| `core/.../detection/DetectionEngine` | 탐지 기준 9개 |
| `core/.../workflow/CaseWorkflow` | 상태 전이와 결재 조건 |
| `core/.../cdd/CddPolicy` | 고객확인 판정과 지급 차단 |
| `app` | API, 저장, 로그인. 기능별 패키지로 나눔 |
| `app/.../detection/DetectionService` | 거래 등록 뒤 바뀐 고객과 업체만 다시 탐지 |
| `app/.../strcase` | 의심거래 건 조회와 처리 |
| `frontend` | React 화면. 실행 방법은 `frontend/README.md` |
| `docs` | 일반 고객용 설명 자료(PowerPoint 17장, 발표자 노트 포함) |

거래를 등록하면 고객(업체) 잠금, 저장, 탐지, 건 생성을 한 트랜잭션에서 처리합니다.
서버가 여러 대여도 `detection_lock` 행 잠금과 `uq_case_group` 유일 제약 때문에 같은 건이 두 번 생기지 않습니다.

## 권한

| 역할 | 할 수 있는 일 |
| --- | --- |
| STAFF 담당자 | 고객·계약·거래 등록, 조사, 결재 요청, 보고 완료 기록 |
| HEAD 보고책임자 | 조회, 승인, 반려 |
| ADMIN 관리자 | 사용자, 탐지 기준, 가중치, 공휴일, 요주의 명단. 의심거래는 볼 수 없음 |

## API

| 메서드와 경로 | 설명 |
| --- | --- |
| `POST /api/customers`, `GET /api/customers` | 고객 등록, 검색 |
| `POST /api/customers/{id}/cdd` | 고객확인 완료 |
| `GET /api/contracts/cdd-judgement` | 고객확인 시점 판정 |
| `POST /api/contracts` | 계약 등록 |
| `POST /api/transactions`, `/bulk` | 거래 등록(한 번에 500건까지). 새로 생긴 건 번호를 돌려줌 |
| `GET /api/cases`, `/dashboard`, `/{id}` | 의심거래 목록, 현황, 상세 |
| `POST /api/cases/{id}/start` | 조사 시작 |
| `PUT /api/cases/{id}/opinion` | 확인 항목과 의견 저장 |
| `POST /api/cases/{id}/submit` | 결재 요청(`REPORT` 또는 `EXCLUDE`) |
| `POST /api/cases/{id}/approve`, `/reject` | 승인, 반려 |
| `POST /api/cases/{id}/reported` | FIU 보고 완료 기록 |
| `GET /api/ctr`, `POST /api/ctr/reports` | 고액현금거래 조회, 보고 완료 기록 |
| `/api/settings/...` | 기준, 가중치, 공휴일, 명단, `POST rescan` 전체 재점검 |
| `GET /api/me` | 로그인한 사람의 이름과 역할 |
| `/api/users` | 사용자 등록, 사용 중지 |

건을 바꾸는 요청에는 조회할 때 받은 `version`을 함께 보냅니다. 그사이 바뀌었으면 409를 돌려줍니다.

## 웹 프로토타입과 다른 점

- 본인이 요청한 건은 본인이 결재할 수 없습니다(`aml.allow-self-approval`).
- 등록한 거래는 수정하거나 지우는 API가 없습니다.
- 기준을 느슨하게 바꿔도 이미 생긴 신규 건은 사라지지 않습니다. 제외하려면 결재를 거칩니다.
- 보고 완료에는 FIU 접수번호가 필요합니다.

## 운영 전에 해야 할 일

- 고객 이름 암호화, 개인정보 접속기록, 사내 SSO 연동, HTTPS
- 로그인 실패 횟수 제한
- FIU 보고 시스템과 제재 명단 연동. 지금은 아무것도 외부로 보내지 않습니다.
- 공휴일 입력. 2026년 성탄절과 2027년 신정만 들어 있습니다.
- 상품 위험점수, 등급 경계, 재확인 주기, 탐지 기준값은 예시이므로 회사 기준으로 확정
