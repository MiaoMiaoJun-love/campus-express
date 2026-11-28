package com.campus.express.model;

/** 驿站工作人员：负责入库、核销出库、异常处理。 */
public class Worker extends User {
    public Worker() {
        super();
    }

    public Worker(String userNo, String name, String station) {
        super(userNo, name, station);
    }

    @Override
    public Role role() {
        return Role.WORKER;
    }

    public String station() {
        return getOrg();
    }
}
