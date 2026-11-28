package com.campus.express.model;

/** 包裹状态机：站内待取 -> 代取中 / 已取件 / 超时滞留 / 已退回。 */
public enum ParcelStatus {
    IN_STATION("站内待取"),
    PROXY_ASSIGNED("代取中"),
    PICKED("已取件"),
    OVERDUE("超时滞留"),
    RETURNED("已退回");

    private final String label;

    ParcelStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** 当前状态是否允许流转到目标状态（封装业务规则，UI 与 Service 共用）。 */
    public boolean canTransferTo(ParcelStatus next) {
        if (next == null || next == this) {
            return false;
        }
        return switch (this) {
            case IN_STATION -> next == PROXY_ASSIGNED || next == PICKED || next == OVERDUE || next == RETURNED;
            case OVERDUE -> next == PICKED || next == PROXY_ASSIGNED || next == RETURNED;
            case PROXY_ASSIGNED -> next == PICKED || next == IN_STATION;
            case PICKED, RETURNED -> false;
        };
    }

    public boolean isWaiting() {
        return this == IN_STATION || this == OVERDUE;
    }
}
