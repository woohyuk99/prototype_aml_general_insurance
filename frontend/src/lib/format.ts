const pad = (n: number) => String(n).padStart(2, '0');

/** 480000000 → "4억 8,000만원" */
export function won(amount: number): string {
  const man = Math.round(amount / 10_000);
  const eok = Math.floor(man / 10_000);
  const rest = man % 10_000;
  if (eok === 0) return `${rest.toLocaleString('ko-KR')}만원`;
  return `${eok.toLocaleString('ko-KR')}억${rest ? ` ${rest.toLocaleString('ko-KR')}만` : ''}원`;
}

/** 날짜를 "2026-12-22"로 쓴다. toISOString은 세계표준시라 한국 새벽에 하루가 밀린다. */
export function isoDate(date: Date): string {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export const today = () => isoDate(new Date());

export function addDays(iso: string, days: number): string {
  const [y = 0, m = 1, d = 1] = iso.split('-').map(Number);
  return isoDate(new Date(y, m - 1, d + days));
}

export function daysUntil(iso: string, from = today()): number {
  return Math.round((Date.parse(iso) - Date.parse(from)) / 86_400_000);
}

export function dueLabel(iso: string, from = today()): string {
  const days = daysUntil(iso, from);
  if (days < 0) return `${-days}일 지남`;
  if (days === 0) return '오늘까지';
  return days === 1 ? '내일까지' : `${days}일 남음`;
}

export function dateTime(iso: string): string {
  const d = new Date(iso);
  return `${isoDate(d)} ${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** "9,500,000원"처럼 써도 숫자로 읽는다. 숫자가 아니면 NaN */
export function parseAmount(text: string): number {
  const cleaned = text.replace(/[,\s원]/g, '');
  return /^\d+$/.test(cleaned) ? Number(cleaned) : NaN;
}
