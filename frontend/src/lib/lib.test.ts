import { describe, expect, it } from 'vitest';
import { CSV_HEADER, parseCsv, toTransactions } from './csv';
import { addDays, dueLabel, parseAmount, won } from './format';

describe('금액과 날짜', () => {
  it('금액을 억과 만으로 쓴다', () => {
    expect(won(480_000_000)).toBe('4억 8,000만원');
    expect(won(100_000_000)).toBe('1억원');
    expect(won(9_500_000)).toBe('950만원');
  });
  it('쉼표가 있는 금액을 읽고 숫자가 아니면 NaN이다', () => {
    expect(parseAmount('9,500,000원')).toBe(9_500_000);
    expect(parseAmount('-1')).toBeNaN();
    expect(parseAmount('')).toBeNaN();
  });
  it('남은 날을 센다', () => {
    expect(dueLabel('2026-12-28', '2026-12-22')).toBe('6일 남음');
    expect(dueLabel('2026-12-23', '2026-12-22')).toBe('내일까지');
    expect(dueLabel('2026-12-20', '2026-12-22')).toBe('2일 지남');
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01');
  });
});

describe('CSV', () => {
  it('따옴표 안의 쉼표는 나누지 않는다', () => {
    expect(parseCsv('a,"b,""c"""\r\n1,2\n')).toEqual([['a', 'b,"c"'], ['1', '2']]);
  });
  it('거래로 바꾸고 틀린 줄은 줄 번호를 알려준다', () => {
    const text = `${CSV_HEADER}\nL-1,2026-12-01,보험료 납입,"9,500,000",김가상,본인,Y,강남지점,\nL-1,12/01,보험료 납입,1,김가상,본인,N,,`;
    const { transactions, errors } = toTransactions(text);
    expect(transactions).toEqual([{
      policyNo: 'L-1', type: 'PREMIUM', tradeOn: '2026-12-01', amount: 9_500_000, counterparty: '김가상',
      relation: 'SELF', cash: true, branch: '강남지점', beneficiaryVerified: false,
    }]);
    expect(errors).toEqual(['3번째 줄: 거래일을(를) 확인하세요.']);
  });
});
