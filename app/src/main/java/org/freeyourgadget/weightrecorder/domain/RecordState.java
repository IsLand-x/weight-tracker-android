/* SPDX-License-Identifier: AGPL-3.0-or-later */
package org.freeyourgadget.weightrecorder.domain;

public enum RecordState {
    LOCAL("local", "仅本机"),
    PENDING("pending", "等待发送"),
    SENDING("sending", "正在发送"),
    SUCCESS("success", "已记录"),
    FAILED("failed", "发送未确认");

    public final String code;
    public final String label;

    RecordState(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static RecordState fromCode(String code) {
        if (code == null) return LOCAL;
        switch (code) {
            case "pending": return PENDING;
            case "sending": return SENDING;
            case "success": return SUCCESS;
            case "failed": return FAILED;
            default: return LOCAL;
        }
    }

    public boolean canManualSend() {
        return this == FAILED || this == LOCAL;
    }
}
