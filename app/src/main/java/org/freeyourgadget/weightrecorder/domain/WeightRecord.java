/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.domain;

public final class WeightRecord {
    public final long id;
    public final long timeMillis;
    public final double weight;
    public final String device;
    public final String endpoint;
    public final String state;
    public final String message;
    public final String source;

    public WeightRecord(
            long id,
            long timeMillis,
            double weight,
            String device,
            String endpoint,
            String state,
            String message,
            String source
    ) {
        this.id = id;
        this.timeMillis = timeMillis;
        this.weight = weight;
        this.device = device == null ? "" : device;
        this.endpoint = endpoint == null ? "" : endpoint;
        this.state = state == null ? RecordState.LOCAL.code : state;
        this.message = message == null ? "" : message;
        this.source = source == null ? "live" : source;
    }

    public RecordState parsedState() {
        return RecordState.fromCode(state);
    }

    public boolean isScreenshotRestore() {
        return "screenshot-restore".equals(source);
    }
}
