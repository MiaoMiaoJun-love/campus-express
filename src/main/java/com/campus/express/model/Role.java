package com.campus.express.model;

/** 用户角色：学生、驿站工作人员、系统管理员。 */
public enum Role {
    STUDENT("学生"),
    WORKER("驿站工作人员"),
    ADMIN("系统管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Role of(String name) {
        if (name == null) {
            throw new IllegalArgumentException("角色不能为空");
        }
        return Role.valueOf(name.trim().toUpperCase());
    }
}
