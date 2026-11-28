package com.campus.express.repo;

import com.campus.express.db.Db;
import com.campus.express.model.OpLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 操作日志 JDBC 仓储：只追加不修改。 */
public class JdbcLogRepository {
    public void append(OpLog log) {
        String sql = "INSERT INTO op_log (op_time, actor, action, detail) VALUES (?,?,?,?)";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, SqlSupport.ts(log.getOpTime()));
            ps.setString(2, log.getActor());
            ps.setString(3, log.getAction());
            ps.setString(4, log.getDetail());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("写日志失败：" + e.getMessage(), e);
        }
    }

    public List<OpLog> recent(int limit) {
        String sql = "SELECT id, op_time, actor, action, detail FROM op_log ORDER BY id DESC LIMIT ?";
        List<OpLog> list = new ArrayList<>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OpLog log = new OpLog();
                    log.setId(rs.getLong("id"));
                    log.setOpTime(SqlSupport.dt(rs, "op_time"));
                    log.setActor(rs.getString("actor"));
                    log.setAction(rs.getString("action"));
                    log.setDetail(rs.getString("detail"));
                    list.add(log);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询日志失败：" + e.getMessage(), e);
        }
        return list;
    }

    public int count() {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM op_log");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("统计日志失败：" + e.getMessage(), e);
        }
    }
}
