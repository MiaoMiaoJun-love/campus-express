package com.campus.express.model;

import java.time.LocalDateTime;

/**
 * 用户抽象类：学生、驿站工作人员、管理员都继承它。
 * 体现「封装 + 继承 + 多态」：角色差异由子类实现 role() / 组织信息。
 */
public abstract class User {
    private String userNo;      // 学号 / 工号，登录账号
    private String name;
    private String phone;
    private String passwordHash;
    private int credit = 100;   // 信誉分
    private String org;         // 班级 / 所属驿站 / 职务
    private LocalDateTime createdAt = LocalDateTime.now();

    protected User() {
    }

    protected User(String userNo, String name, String org) {
        this.userNo = userNo;
        this.name = name;
        this.org = org;
    }

    /** 子类必须给出自己的角色。 */
    public abstract Role role();

    public String roleLabel() {
        return role().label();
    }

    /** 信誉等级：把规则放在模型里，UI 只负责显示。 */
    public String creditLevel() {
        if (credit >= 95) {
            return "优秀";
        }
        if (credit >= 80) {
            return "良好";
        }
        if (credit >= 60) {
            return "一般";
        }
        return "受限";
    }

    public String displayName() {
        return name + "（" + userNo + "）";
    }

    protected String getOrg() {
        return org;
    }

    public String getOrgValue() {
        return org;
    }

    public String getUserNo() {
        return userNo;
    }

    public void setUserNo(String userNo) {
        this.userNo = userNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public int getCredit() {
        return credit;
    }

    public void setCredit(int credit) {
        // 信誉分范围 0 ~ 120：满分 100，超额完成代取可以累加到 120，作为「信用优秀」的荣誉值
        this.credit = Math.max(0, Math.min(120, credit));
    }

    public void changeCredit(int delta) {
        setCredit(credit + delta);
    }

    public void setOrg(String org) {
        this.org = org;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
