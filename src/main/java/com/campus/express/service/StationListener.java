package com.campus.express.service;

/** 业务事件监听器：Service 发生入库/接单等动作时通知界面刷新（观察者模式）。 */
@FunctionalInterface
public interface StationListener {
    void onEvent(String message);
}
