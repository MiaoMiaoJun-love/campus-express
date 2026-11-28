package com.campus.express.model;

/** 代取委托状态机：待接单 -> 已接单 -> 已完成 / 已取消。 */
public enum TaskStatus {
    WAITING("待接单"),
    ACCEPTED("已接单"),
    COMPLETED("已完成"),
    CANCELLED("已取消");

    private final String label;

    TaskStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isActive() {
        return this == WAITING || this == ACCEPTED;
    }
}
