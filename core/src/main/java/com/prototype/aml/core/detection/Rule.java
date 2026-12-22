package com.prototype.aml.core.detection;

import java.util.List;

/** 탐지 기준 9개. threshold 단위는 unit을 따른다(금액은 만원). */
public enum Rule {
    R01("고액 납입 후 단기 해지", Stage.REFUND, 60, "일 이내",
            "납입 자금의 출처 확인", "해지 사유와 손실 감수 이유 확인", "환급 계좌 예금주와 계약자 관계 확인"),
    R02("제3자 보험료 대납", Stage.PREMIUM, 3000, "만원 이상",
            "대납자와 계약자 관계 확인", "계약자 소득 대비 보험료 수준 확인", "대납자의 다른 계약 대납 이력 조회"),
    R03("계약자 변경 직후 해지·청구", Stage.CHANGE, 28, "일 이내",
            "변경 사유와 증빙 확인", "새 계약자 고객확인 이행 여부 확인", "양도 대가를 주고받았는지 확인"),
    R04("과오납 후 다른 계좌 환급", Stage.REFUND, 1000, "만원 이상",
            "과오납 경위 확인", "납입 계좌와 환급 계좌 예금주 비교", "최근 1년 과오납 이력 조회"),
    R05("동일 업체 반복 청구", Stage.CLAIM, 6, "건 이상",
            "사고 당사자 중복 확인", "보험사기 조사 부서 이력 조회", "업체 대표자와 청구인 관계 확인"),
    R06("현금 분할 납입", Stage.PREMIUM, 2000, "만원 이상",
            "날짜별 현금 납입 내역 확인", "현금으로 내는 이유 확인", "고액현금거래 보고 회피 정황 검토"),
    R07("해상·적하 고위험 항로", Stage.UNDERWRITING, 70, "점 이상",
            "선하증권과 실제 항로 비교", "화주·수하인 제재 명단 대조", "법인 실제소유자 확인"),
    R08("보험금 제3자 계좌 지급", Stage.CLAIM, 2000, "만원 이상",
            "수익자 본인 의사 확인", "수취인과 수익자 관계 확인", "지급 요청 채널과 접속 정보 확인"),
    R09("요주의 명단 일치", Stage.UNDERWRITING, 0, "",
            "생년월일·등록번호로 동일인 여부 확인", "명단 등재 사유 확인", "거래 제한 필요 여부 판단");

    private final String title;
    private final Stage stage;
    private final int defaultThreshold;
    private final String unit;
    private final List<String> checks;

    Rule(String title, Stage stage, int defaultThreshold, String unit, String... checks) {
        this.title = title;
        this.stage = stage;
        this.defaultThreshold = defaultThreshold;
        this.unit = unit;
        this.checks = List.of(checks);
    }

    public String title() { return title; }

    public Stage stage() { return stage; }

    public int defaultThreshold() { return defaultThreshold; }

    public String unit() { return unit; }

    /** 조사할 때 모두 확인해야 하는 항목 */
    public List<String> checks() { return checks; }
}
