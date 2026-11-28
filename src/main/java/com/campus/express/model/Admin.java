package com.campus.express.model;

/** 系统管理员：管理账号、查看操作日志与全局统计。 */
public class Admin extends User {
    public Admin() {
        super();
    }

    public Admin(String userNo, String name, String jobTitle) {
        super(userNo, name, jobTitle);
    }

    @Override
    public Role role() {
        return Role.ADMIN;
    }

    public String jobTitle() {
        return getOrg();
    }
}
