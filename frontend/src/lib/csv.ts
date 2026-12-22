import type { CreateTxn } from '../api/types';
import { parseAmount } from './format';
import { keyOf, RELATION, TXN_TYPE } from './labels';

export const CSV_HEADER = '증권번호,거래일,유형,금액,상대방,관계,현금,지점,수익자확인';
const MAX_ROWS = 500;

/** 따옴표로 감싼 칸과 그 안의 쉼표, 줄바꿈까지 읽는다. */
export function parseCsv(text: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = '';
  let quoted = false;
  const source = text.replace(/^\ufeff/, '').replace(/\r\n?/g, '\n');
  for (let i = 0; i < source.length; i++) {
    const ch = source[i];
    if (quoted) {
      if (ch !== '"') cell += ch;
      else if (source[i + 1] === '"') { cell += '"'; i++; }
      else quoted = false;
    } else if (ch === '"') quoted = true;
    else if (ch === ',') { row.push(cell.trim()); cell = ''; }
    else if (ch === '\n') { row.push(cell.trim()); rows.push(row); row = []; cell = ''; }
    else cell += ch;
  }
  row.push(cell.trim());
  rows.push(row);
  return rows.filter((r) => r.some((c) => c !== ''));
}

export interface CsvResult { transactions: CreateTxn[]; errors: string[] }

/** 첫 줄은 제목 줄로 보고 건너뛴다. 업무 규칙은 백엔드가 검사하므로 여기서는 형식만 본다. */
export function toTransactions(text: string): CsvResult {
  const rows = parseCsv(text).slice(1);
  const transactions: CreateTxn[] = [];
  const errors: string[] = [];
  if (rows.length === 0) errors.push('제목 줄 아래에 거래를 한 줄 이상 넣으세요.');
  if (rows.length > MAX_ROWS) errors.push(`한 번에 ${MAX_ROWS}건까지 올릴 수 있습니다.`);
  rows.forEach((r, i) => {
    const [policyNo = '', tradeOn = '', typeName = '', amountText = '', counterparty = '', relationName = '',
      cash = '', branch = '', verified = ''] = r;
    const type = keyOf(TXN_TYPE, typeName);
    const relation = keyOf(RELATION, relationName);
    const amount = type === 'PARTY_CHANGE' && amountText === '' ? 0 : parseAmount(amountText);
    const wrong = !policyNo ? '증권번호' : !/^\d{4}-\d{2}-\d{2}$/.test(tradeOn) ? '거래일' : !type ? '유형'
      : Number.isNaN(amount) ? '금액' : !counterparty ? '상대방' : !relation ? '관계' : null;
    if (wrong || !type || !relation) {
      errors.push(`${i + 2}번째 줄: ${wrong}을(를) 확인하세요.`);
      return;
    }
    transactions.push({
      policyNo, type, tradeOn, amount, counterparty, relation, cash: /^y/i.test(cash), branch,
      beneficiaryVerified: /^y/i.test(verified),
    });
  });
  return { transactions, errors };
}

/** 엑셀에서 저장한 CSV는 UTF-8이 아니라 EUC-KR일 때가 많다. */
export async function readCsvFile(file: File): Promise<string> {
  const bytes = await file.arrayBuffer();
  try {
    return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
  } catch {
    return new TextDecoder('euc-kr').decode(bytes);
  }
}
