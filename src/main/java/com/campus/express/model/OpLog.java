package com.campus.express.model;

import java.time.LocalDateTime;

/** 操作日志：入库、核销、接单等关键动作都留痕，便于答辩演示与追溯。 */
public class OpLog {
    private long id;
    private LocalDateTime opTime = LocalDateTime.now();
    private String actor;
    private String action;
    private String detail;

    public OpLog() {
    }

    public OpLog(String actor, String action, String detail) {
        this.actor = actor;
        this.action = action;
        this.detail = detail;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public LocalDateTime getOpTime() {
        return opTime;
    }

    public void setOpTime(LocalDateTime opTime) {
        this.opTime = opTime;
    }

    public String getActor() {
        return actor;
    }

    public void setActor(String actor) {
        this.actor = actor;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }
}
