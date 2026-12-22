/** 백엔드가 돌려준 오류. message는 화면에 그대로 보여줄 수 있는 문장이다. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

// 로그인 정보는 이 변수에만 둔다. localStorage에 넣으면 다른 스크립트가 읽을 수 있다.
// 그래서 새로고침하면 다시 로그인해야 한다.
let authorization: string | null = null;
let onExpired: () => void = () => {};

export function setCredentials(username: string, password: string) {
  authorization = 'Basic ' + btoa(`${username}:${password}`);
}

export function clearCredentials() {
  authorization = null;
}

/** 로그인이 풀렸을 때(401) 부를 함수를 등록한다. */
export function setExpiredHandler(handler: () => void) {
  onExpired = handler;
}

export async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  let response: Response;
  try {
    response = await fetch('/api' + path, {
      method,
      headers: {
        ...(authorization ? { Authorization: authorization } : {}),
        ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, '서버에 연결할 수 없습니다. 백엔드가 켜져 있는지 확인하세요.');
  }
  const text = await response.text();
  if (!response.ok) {
    if (response.status === 401) onExpired();
    throw new ApiError(response.status, errorMessage(response.status, text));
  }
  return (text ? JSON.parse(text) : undefined) as T;
}

function errorMessage(status: number, text: string): string {
  try {
    const detail = (JSON.parse(text) as { detail?: unknown }).detail;
    if (typeof detail === 'string' && detail) return detail;
  } catch {
    // JSON이 아닌 오류 응답은 아래 기본 문장을 쓴다.
  }
  if (status === 401) return '아이디나 비밀번호가 맞지 않습니다.';
  if (status === 403) return '이 작업을 할 권한이 없습니다.';
  if (status >= 500) return '서버에 문제가 생겼습니다. 잠시 뒤 다시 시도하세요.';
  return `요청을 처리하지 못했습니다(${status}).`;
}
