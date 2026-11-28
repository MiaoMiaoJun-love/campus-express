package com.campus.express.model;

/** 学生：可以查包裹、发布代取委托、接单赚酬金。 */
public class Student extends User {
    public Student() {
        super();
    }

    public Student(String userNo, String name, String className) {
        super(userNo, name, className);
    }

    @Override
    public Role role() {
        return Role.STUDENT;
    }

    public String className() {
        return getOrg();
    }
}
