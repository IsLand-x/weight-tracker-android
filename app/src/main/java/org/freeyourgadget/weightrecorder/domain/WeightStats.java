/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.domain;

import java.util.List;

public final class WeightStats {
    public final int count;
    public final double min;
    public final double max;
    public final double average;

    private WeightStats(int count, double min, double max, double average) {
        this.count = count;
        this.min = min;
        this.max = max;
        this.average = average;
    }

    public static WeightStats compute(List<WeightRecord> records) {
        if (records == null || records.isEmpty()) {
            return new WeightStats(0, 0, 0, 0);
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double sum = 0;
        for (WeightRecord record : records) {
            min = Math.min(min, record.weight);
            max = Math.max(max, record.weight);
            sum += record.weight;
        }
        return new WeightStats(records.size(), min, max, sum / records.size());
    }

    public static WeightStats computeInWindow(List<WeightRecord> allRecords, long startMillis, long endMillis) {
        if (allRecords == null || allRecords.isEmpty()) {
            return new WeightStats(0, 0, 0, 0);
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        double sum = 0;
        int count = 0;
        for (WeightRecord record : allRecords) {
            if (record.timeMillis >= startMillis && record.timeMillis <= endMillis) {
                min = Math.min(min, record.weight);
                max = Math.max(max, record.weight);
                sum += record.weight;
                count++;
            }
        }
        if (count == 0) {
            return new WeightStats(0, 0, 0, 0);
        }
        return new WeightStats(count, min, max, sum / count);
    }
}
