package com.prototype.aml.core.support;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

public final class BusinessDays {
    /** 의심되는 거래로 결정한 날부터 3영업일 이내(특정 금융거래정보 보고 및 감독규정 제3조) */
    public static final int STR_REPORT_DAYS = 3;

    private BusinessDays() { }

    /** 기준일 다음 날부터 주말과 공휴일을 빼고 센다. */
    public static LocalDate plus(LocalDate from, int days, Set<LocalDate> holidays) {
        LocalDate date = from;
        for (int left = days; left > 0; ) {
            date = date.plusDays(1);
            boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(date)) left--;
        }
        return date;
    }

    public static LocalDate strDueOn(LocalDate decidedOn, Set<LocalDate> holidays) {
        return plus(decidedOn, STR_REPORT_DAYS, holidays);
    }
}
