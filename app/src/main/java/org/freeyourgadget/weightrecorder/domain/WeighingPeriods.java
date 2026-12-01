/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.domain;

import java.util.Calendar;
import java.util.Locale;

/** Daily local-time ranges. Start is inclusive, end is exclusive. */
public final class WeighingPeriods {
    public static final int DEFAULT_START = 0;
    public static final int DEFAULT_END = 12 * 60;
    public final int morningStart;
    public final int morningEnd;

    public WeighingPeriods(int start, int end) {
        if (start < 0 || start >= 1440 || end < 0 || end >= 1440 || start == end) {
            throw new IllegalArgumentException("上午开始和结束时间必须不同");
        }
        this.morningStart = start;
        this.morningEnd = end;
    }

    public boolean isMorning(long timeMillis) {
        Calendar local = Calendar.getInstance();
        local.setTimeInMillis(timeMillis);
        return isMorningMinute(local.get(Calendar.HOUR_OF_DAY) * 60 + local.get(Calendar.MINUTE));
    }

    public boolean isMorningMinute(int minute) {
        return morningStart < morningEnd
                ? minute >= morningStart && minute < morningEnd
                : minute >= morningStart || minute < morningEnd;
    }

    public String label(long timeMillis) {
        return isMorning(timeMillis) ? "上午" : "下午";
    }

    public static String time(int minute) {
        return String.format(Locale.getDefault(), "%02d:%02d", minute / 60, minute % 60);
    }

    public String morningRange() {
        return range(morningStart, morningEnd);
    }

    public String afternoonRange() {
        return range(morningEnd, morningStart);
    }

    private static String range(int start, int end) {
        return time(start) + " — " + time(end) + (start > end ? "（跨午夜）" : "");
    }
}
