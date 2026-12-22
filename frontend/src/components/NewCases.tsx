import { Link } from 'react-router';

/** 등록하자마자 탐지된 의심거래를 알려준다. */
export function NewCases({ ids }: { ids: number[] }) {
  if (ids.length === 0) return <div className="result ok" role="status"><strong>탐지 기준에 걸린 거래가 없습니다</strong></div>;
  return (
    <div className="result" role="status">
      <strong>의심거래 {ids.length}건을 찾았습니다</strong>
      <p className="row">{ids.map((id) => <Link key={id} to={`/cases/${id}`}>{id}번 건 보기</Link>)}</p>
    </div>
  );
}
