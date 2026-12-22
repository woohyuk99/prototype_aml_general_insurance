package com.prototype.aml.core.support;

/** 업무 규칙을 어겼을 때 던진다. 메시지는 화면에 그대로 보여줄 수 있게 쓴다. */
public class AmlException extends RuntimeException {
    public enum Code { NOT_FOUND, CONFLICT, RULE_VIOLATION }

    private final Code code;

    public AmlException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code code() { return code; }

    public static AmlException notFound(String what) {
        return new AmlException(Code.NOT_FOUND, what + "을(를) 찾을 수 없습니다.");
    }

    public static AmlException conflict(String message) { return new AmlException(Code.CONFLICT, message); }

    public static AmlException violation(String message) { return new AmlException(Code.RULE_VIOLATION, message); }
}
