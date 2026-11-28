package com.campus.express.ui;

/** 面板里弹提示 / 更新底部状态栏的统一出口。 */
public interface StatusSink {
    void status(String message);
}
