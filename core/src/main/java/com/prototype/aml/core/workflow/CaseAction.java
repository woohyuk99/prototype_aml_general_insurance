package com.prototype.aml.core.workflow;

public enum CaseAction {
    START("조사 시작"), SUBMIT("결재 요청"), APPROVE("승인"), REJECT("반려"), MARK_REPORTED("FIU 보고 완료");

    private final String label;

    CaseAction(String label) { this.label = label; }

    public String label() { return label; }
}
