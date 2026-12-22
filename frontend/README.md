# 손해보험 자금세탁방지 시스템 프로토타입 화면

React 19, TypeScript, Vite로 만든 화면입니다. `prototype-insurance-aml` 백엔드 API를 씁니다. Node.js 22 이상이 필요합니다.

## 실행

```bash
npm install
npm run dev      # http://localhost:5173, /api 요청은 localhost:8080 백엔드로 넘어감
```

백엔드 주소가 다르면 `API_URL` 환경변수로 바꿉니다.

백엔드 없이 화면만 보려면 다른 터미널에서 가짜 서버를 켭니다. 백엔드와 같은 8080 포트를 쓰므로 둘 중 하나만 켜세요.

```bash
npm run mock     # 계정 staff, head, admin / 비밀번호 local-test-password
```

가짜 서버는 탐지 기준 9개 중 R01, R02, R08만 흉내 냅니다.

```bash
npm test         # 금액, 날짜, CSV 단위 시험
npm run build    # 타입 검사 뒤 dist 폴더에 배포 파일 생성
```

## 구조

| 위치 | 하는 일 |
| --- | --- |
| `src/api/types.ts` | 백엔드 Java record와 같은 모양의 타입 |
| `src/api/client.ts` | fetch 한 곳. 로그인 정보와 오류 처리 |
| `src/api/endpoints.ts` | API 주소 목록 |
| `src/auth.tsx` | 로그인한 사람과 역할 |
| `src/pages` | 메뉴 하나에 파일 하나 |
| `src/components/CaseActions.tsx` | 상태와 역할에 따른 조사·결재 버튼 |

처음 읽을 때는 `CaseListPage.tsx` → `endpoints.ts` → `client.ts` 순서가 쉽습니다.

- 서버에서 가져온 데이터는 TanStack Query(`useQuery`)가 관리하고, 입력 중인 값만 `useState`에 둡니다.
- 저장은 모두 `useSave`를 거칩니다. 성공하면 화면의 데이터를 다시 불러옵니다.
- 버튼을 숨기는 것은 편의일 뿐이고 실제 권한은 백엔드가 막습니다.

## 배포할 때

- `dist`와 `/api`를 같은 주소에서 제공하세요(nginx 등). 그러면 CORS 설정이 필요 없습니다. 없는 경로는 `index.html`로 돌려야 새로고침이 됩니다.
- 비밀번호를 요청마다 보내는 HTTP Basic 방식이라 HTTPS가 꼭 필요합니다.
- 로그인 정보는 메모리에만 두므로 새로고침하면 다시 로그인합니다. 운영에서는 사내 SSO로 바꾸세요.
