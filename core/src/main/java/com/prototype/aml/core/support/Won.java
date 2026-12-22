package com.prototype.aml.core.support;

import java.util.Locale;

public final class Won {
    private static final long EOK = 10_000;

    private Won() { }

    /** 만원 단위로 반올림해 "4억 8,000만원" 형태로 쓴다. */
    public static String format(long amount) {
        long man = Math.round(amount / 10_000d);
        long eok = man / EOK;
        long rest = man % EOK;
        if (eok == 0) return String.format(Locale.KOREA, "%,d만원", rest);
        return rest == 0 ? String.format(Locale.KOREA, "%,d억원", eok)
                : String.format(Locale.KOREA, "%,d억 %,d만원", eok, rest);
    }
}
