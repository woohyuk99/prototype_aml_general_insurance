package com.prototype.aml.core.support;

import java.util.Locale;

public final class Names {
    private Names() { }

    /** 이름 비교용 정규화. 공백과 법인 표기를 빼고 소문자로 바꾼다. */
    public static String normalize(String name) {
        return name == null ? "" : name.replaceAll("\\s|\\(주\\)|㈜|주식회사", "").toLowerCase(Locale.ROOT);
    }
}
