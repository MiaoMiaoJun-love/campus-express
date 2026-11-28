package com.campus.express.service;

import com.campus.express.exception.BusinessException;
import com.campus.express.model.Role;
import com.campus.express.model.Student;
import com.campus.express.model.User;
import com.campus.express.repo.JdbcUserRepository;
import com.campus.express.util.PasswordUtil;

/** 登录与账号注册。 */
public class AuthService {
    private final JdbcUserRepository users = new JdbcUserRepository();

    public User login(String account, String rawPassword) {
        if (account == null || account.isBlank()) {
            throw new BusinessException("请输入学号 / 工号");
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new BusinessException("请输入密码");
        }
        User user = users.findByAccount(account.trim())
                .orElseThrow(() -> new BusinessException("账号不存在：" + account.trim()));
        if (!PasswordUtil.matches(rawPassword, user.getPasswordHash())) {
            throw new BusinessException("密码错误，请重新输入");
        }
        return user;
    }

    /** 管理员新增学生账号。 */
    public Student createStudent(String userNo, String name, String className, String rawPassword) {
        if (userNo == null || userNo.isBlank() || name == null || name.isBlank()) {
            throw new BusinessException("学号和姓名不能为空");
        }
        if (users.findById(userNo.trim()).isPresent()) {
            throw new BusinessException("账号已存在：" + userNo);
        }
        Student s = new Student(userNo.trim(), name.trim(), className == null ? "" : className.trim());
        s.setPasswordHash(PasswordUtil.hash(rawPassword == null || rawPassword.isBlank() ? "123456" : rawPassword));
        users.save(s);
        return s;
    }

    public void resetPassword(String userNo, String rawPassword) {
        User u = users.findById(userNo).orElseThrow(() -> new BusinessException("账号不存在：" + userNo));
        u.setPasswordHash(PasswordUtil.hash(rawPassword));
        users.save(u);
    }

    public JdbcUserRepository users() {
        return users;
    }

    public String homeOf(User user) {
        return user.role() == Role.ADMIN ? "全局管理" : user.getOrgValue();
    }
}
