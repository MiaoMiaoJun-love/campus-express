package com.campus.express.repo;

import com.campus.express.db.Db;
import com.campus.express.model.Admin;
import com.campus.express.model.Role;
import com.campus.express.model.Student;
import com.campus.express.model.User;
import com.campus.express.model.Worker;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 用户表 JDBC 仓储：查出来的行按 role 还原成 Student / Worker / Admin（多态）。 */
public class JdbcUserRepository implements Repository<User> {
    private static final String COLS = "user_no, name, role, phone, password_hash, credit, org, created_at";

    @Override
    public Optional<User> findById(String id) {
        String sql = "SELECT " + COLS + " FROM sys_user WHERE user_no = ?";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询用户失败：" + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT " + COLS + " FROM sys_user ORDER BY role, user_no";
        List<User> list = new ArrayList<>();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询用户列表失败：" + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public void save(User user) {
        String update = "UPDATE sys_user SET name=?, role=?, phone=?, password_hash=?, credit=?, org=? WHERE user_no=?";
        String insert = "INSERT INTO sys_user (" + COLS + ") VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = Db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(update)) {
                ps.setString(1, user.getName());
                ps.setString(2, user.role().name());
                ps.setString(3, user.getPhone());
                ps.setString(4, user.getPasswordHash());
                ps.setInt(5, user.getCredit());
                ps.setString(6, user.getOrgValue());
                ps.setString(7, user.getUserNo());
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setString(1, user.getUserNo());
                ps.setString(2, user.getName());
                ps.setString(3, user.role().name());
                ps.setString(4, user.getPhone());
                ps.setString(5, user.getPasswordHash());
                ps.setInt(6, user.getCredit());
                ps.setString(7, user.getOrgValue());
                ps.setTimestamp(8, SqlSupport.ts(user.getCreatedAt()));
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("保存用户失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String id) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM sys_user WHERE user_no = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除用户失败：" + e.getMessage(), e);
        }
    }

    @Override
    public int count() {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM sys_user");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("统计用户失败：" + e.getMessage(), e);
        }
    }

    /** 登录用：按账号查人。 */
    public Optional<User> findByAccount(String account) {
        return findById(account);
    }

    /** 入库时按学号找收件人姓名，找不到返回 null。 */
    public String findNameByNo(String userNo) {
        return findById(userNo).map(User::getName).orElse(null);
    }

    private User map(ResultSet rs) throws SQLException {
        Role role = Role.of(rs.getString("role"));
        String no = rs.getString("user_no");
        String name = rs.getString("name");
        String org = rs.getString("org");
        User user = switch (role) {
            case STUDENT -> new Student(no, name, org);
            case WORKER -> new Worker(no, name, org);
            case ADMIN -> new Admin(no, name, org);
        };
        user.setPhone(rs.getString("phone"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setCredit(rs.getInt("credit"));
        user.setCreatedAt(SqlSupport.dt(rs, "created_at"));
        return user;
    }
}
