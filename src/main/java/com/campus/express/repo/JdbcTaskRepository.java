package com.campus.express.repo;

import com.campus.express.db.Db;
import com.campus.express.model.PickupTask;
import com.campus.express.model.TaskStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 代取委托 JDBC 仓储：列表查询都带上发布人/接单人姓名，界面直接显示。 */
public class JdbcTaskRepository implements Repository<PickupTask> {
    private static final String BASE = "SELECT t.id, t.parcel_id, t.tracking_no, t.publisher_no, t.taker_no, t.fee_type, t.reward,"
            + " t.status, t.note, t.create_time, t.accept_time, t.finish_time,"
            + " pu.name AS publisher_name, tu.name AS taker_name"
            + " FROM pickup_task t"
            + " LEFT JOIN sys_user pu ON pu.user_no = t.publisher_no"
            + " LEFT JOIN sys_user tu ON tu.user_no = t.taker_no";

    @Override
    public Optional<PickupTask> findById(String id) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + " WHERE t.id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询委托失败：" + e.getMessage(), e);
        }
    }

    @Override
    public List<PickupTask> findAll() {
        return list(BASE + " ORDER BY t.create_time DESC", null);
    }

    @Override
    public void save(PickupTask t) {
        String update = "UPDATE pickup_task SET parcel_id=?, tracking_no=?, publisher_no=?, taker_no=?, fee_type=?, reward=?,"
                + " status=?, note=?, create_time=?, accept_time=?, finish_time=? WHERE id=?";
        String insert = "INSERT INTO pickup_task (id, parcel_id, tracking_no, publisher_no, taker_no, fee_type, reward, status,"
                + " note, create_time, accept_time, finish_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(update)) {
                ps.setString(1, t.getParcelId());
                ps.setString(2, t.getTrackingNo());
                ps.setString(3, t.getPublisherNo());
                ps.setString(4, t.getTakerNo());
                ps.setString(5, t.getFeeType());
                ps.setDouble(6, t.getReward());
                ps.setString(7, t.getStatus().name());
                ps.setString(8, t.getNote());
                ps.setTimestamp(9, SqlSupport.ts(t.getCreateTime()));
                ps.setTimestamp(10, SqlSupport.ts(t.getAcceptTime()));
                ps.setTimestamp(11, SqlSupport.ts(t.getFinishTime()));
                ps.setString(12, t.getId());
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setString(1, t.getId());
                ps.setString(2, t.getParcelId());
                ps.setString(3, t.getTrackingNo());
                ps.setString(4, t.getPublisherNo());
                ps.setString(5, t.getTakerNo());
                ps.setString(6, t.getFeeType());
                ps.setDouble(7, t.getReward());
                ps.setString(8, t.getStatus().name());
                ps.setString(9, t.getNote());
                ps.setTimestamp(10, SqlSupport.ts(t.getCreateTime()));
                ps.setTimestamp(11, SqlSupport.ts(t.getAcceptTime()));
                ps.setTimestamp(12, SqlSupport.ts(t.getFinishTime()));
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("保存委托失败：" + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String id) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM pickup_task WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除委托失败：" + e.getMessage(), e);
        }
    }

    @Override
    public int count() {
        return countByStatus((TaskStatus[]) null);
    }

    public List<PickupTask> findByPublisher(String publisherNo) {
        return list(BASE + " WHERE t.publisher_no = ? ORDER BY t.create_time DESC", publisherNo);
    }

    public List<PickupTask> findByTaker(String takerNo) {
        return list(BASE + " WHERE t.taker_no = ? ORDER BY t.accept_time DESC", takerNo);
    }

    /** 抢单大厅：所有待接单的委托。 */
    public List<PickupTask> findWaiting() {
        return list(BASE + " WHERE t.status = 'WAITING' ORDER BY t.reward DESC, t.create_time ASC", null);
    }

    /** 同一包裹是否已有未完成的委托（防止重复发布）。 */
    public Optional<PickupTask> findActiveByParcel(String parcelId) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(BASE + " WHERE t.parcel_id = ? AND t.status IN ('WAITING','ACCEPTED') LIMIT 1")) {
            ps.setString(1, parcelId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询委托失败：" + e.getMessage(), e);
        }
    }

    public long nextSeq() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(id, 2) AS UNSIGNED)), 0) + 1 FROM pickup_task";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 1;
        } catch (SQLException e) {
            throw new IllegalStateException("生成委托编号失败：" + e.getMessage(), e);
        }
    }

    /** 统计：不传 status 时统计全部。 */
    public int countByStatus(TaskStatus... statuses) {
        if (statuses == null || statuses.length == 0) {
            return countSql("SELECT COUNT(*) FROM pickup_task");
        }
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < statuses.length; i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        String sql = "SELECT COUNT(*) FROM pickup_task WHERE status IN (" + in + ")";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < statuses.length; i++) {
                ps.setString(i + 1, statuses[i].name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计委托失败：" + e.getMessage(), e);
        }
    }

    private int countSql(String sql) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("统计失败：" + e.getMessage(), e);
        }
    }

    private List<PickupTask> list(String sql, String arg) {
        List<PickupTask> result = new ArrayList<>();
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (arg != null) {
                ps.setString(1, arg);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询委托列表失败：" + e.getMessage(), e);
        }
        return result;
    }

    static PickupTask map(ResultSet rs) throws SQLException {
        PickupTask t = new PickupTask();
        t.setId(rs.getString("id"));
        t.setParcelId(rs.getString("parcel_id"));
        t.setTrackingNo(rs.getString("tracking_no"));
        t.setPublisherNo(rs.getString("publisher_no"));
        t.setPublisherName(rs.getString("publisher_name"));
        t.setTakerNo(rs.getString("taker_no"));
        t.setTakerName(rs.getString("taker_name"));
        t.setFeeType(rs.getString("fee_type"));
        t.setReward(rs.getDouble("reward"));
        t.setStatus(TaskStatus.valueOf(rs.getString("status")));
        t.setNote(rs.getString("note"));
        t.setCreateTime(SqlSupport.dt(rs, "create_time"));
        t.setAcceptTime(SqlSupport.dt(rs, "accept_time"));
        t.setFinishTime(SqlSupport.dt(rs, "finish_time"));
        return t;
    }
}
