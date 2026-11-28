package com.campus.express.repo;

import com.campus.express.db.Db;
import com.campus.express.model.Parcel;
import com.campus.express.model.ParcelStatus;
import com.campus.express.model.Stats;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 包裹表 JDBC 仓储：入库、查询、超时标记、出库统计都走这里。 */
public class JdbcParcelRepository implements Repository<Parcel> {
    private static final String COLS = "id, tracking_no, station, shelf_no, receiver_no, receiver_name, pickup_code, weight, status, inbound_time, picked_time, remark";

    @Override
    public Optional<Parcel> findById(String id) {
        return queryOne("SELECT " + COLS + " FROM parcel WHERE id = ?", id);
    }

    @Override
    public List<Parcel> findAll() {
        return queryList("SELECT " + COLS + " FROM parcel ORDER BY inbound_time DESC");
    }

    @Override
    public void save(Parcel p) {
        String update = "UPDATE parcel SET tracking_no=?, station=?, shelf_no=?, receiver_no=?, receiver_name=?, pickup_code=?,"
                + " weight=?, status=?, inbound_time=?, picked_time=?, remark=? WHERE id=?";
        String insert = "INSERT INTO parcel (" + COLS + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement(update)) {
                bindCore(ps, p);
                ps.setString(12, p.getId());
                if (ps.executeUpdate() > 0) {
                    return;
                }
            }
            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setString(1, p.getId());
                ps.setString(2, p.getTrackingNo());
                ps.setString(3, p.getStation());
                ps.setString(4, p.getShelfNo());
                ps.setString(5, p.getReceiverNo());
                ps.setString(6, p.getReceiverName());
                ps.setString(7, p.getPickupCode());
                ps.setDouble(8, p.getWeight());
                ps.setString(9, p.getStatus().name());
                ps.setTimestamp(10, SqlSupport.ts(p.getInboundTime()));
                ps.setTimestamp(11, SqlSupport.ts(p.getPickedTime()));
                ps.setString(12, p.getRemark());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("保存包裹失败：" + e.getMessage(), e);
        }
    }

    private void bindCore(PreparedStatement ps, Parcel p) throws SQLException {
        ps.setString(1, p.getTrackingNo());
        ps.setString(2, p.getStation());
        ps.setString(3, p.getShelfNo());
        ps.setString(4, p.getReceiverNo());
        ps.setString(5, p.getReceiverName());
        ps.setString(6, p.getPickupCode());
        ps.setDouble(7, p.getWeight());
        ps.setString(8, p.getStatus().name());
        ps.setTimestamp(9, SqlSupport.ts(p.getInboundTime()));
        ps.setTimestamp(10, SqlSupport.ts(p.getPickedTime()));
        ps.setString(11, p.getRemark());
    }

    @Override
    public void delete(String id) {
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM parcel WHERE id = ?")) {
            ps.setString(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("删除包裹失败：" + e.getMessage(), e);
        }
    }

    @Override
    public int count() {
        return countSql("SELECT COUNT(*) FROM parcel");
    }

    public Optional<Parcel> findByTracking(String trackingNo) {
        return queryOne("SELECT " + COLS + " FROM parcel WHERE tracking_no = ?", trackingNo);
    }

    /** 驿站核销：取件码或运单号都能查到。 */
    public Optional<Parcel> findByCodeOrTracking(String key) {
        String sql = "SELECT " + COLS + " FROM parcel WHERE pickup_code = ? OR tracking_no = ? LIMIT 1";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询包裹失败：" + e.getMessage(), e);
        }
    }

    public List<Parcel> findByReceiver(String receiverNo) {
        String sql = "SELECT " + COLS + " FROM parcel WHERE receiver_no = ? ORDER BY inbound_time DESC";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, receiverNo);
            try (ResultSet rs = ps.executeQuery()) {
                List<Parcel> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询我的包裹失败：" + e.getMessage(), e);
        }
    }

    /** 多条件查询：关键字（运单号 / 学号 / 姓名 / 取件码）+ 状态。 */
    public List<Parcel> search(String keyword, ParcelStatus status) {
        StringBuilder sql = new StringBuilder("SELECT " + COLS + " FROM parcel WHERE 1 = 1");
        List<String> args = new ArrayList<>();
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (tracking_no LIKE ? OR receiver_no LIKE ? OR receiver_name LIKE ? OR pickup_code LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (status != null) {
            sql.append(" AND status = ?");
            args.add(status.name());
        }
        sql.append(" ORDER BY inbound_time DESC LIMIT 300");
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql.toString())) {
            for (int i = 0; i < args.size(); i++) {
                ps.setString(i + 1, args.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Parcel> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(map(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询包裹失败：" + e.getMessage(), e);
        }
    }

    /** 下一个包裹编号：P000007 这种。 */
    public long nextSeq() {
        return countSql("SELECT COALESCE(MAX(CAST(SUBSTRING(id, 2) AS UNSIGNED)), 0) + 1 FROM parcel");
    }

    public boolean pickupCodeExists(String code) {
        return countSql("SELECT COUNT(*) FROM parcel WHERE pickup_code = '" + code.replace("'", "") + "'") > 0;
    }

    public int countByStatus(ParcelStatus... statuses) {
        if (statuses.length == 0) {
            return 0;
        }
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < statuses.length; i++) {
            in.append(i == 0 ? "?" : ",?");
        }
        String sql = "SELECT COUNT(*) FROM parcel WHERE status IN (" + in + ")";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < statuses.length; i++) {
                ps.setString(i + 1, statuses[i].name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计包裹失败：" + e.getMessage(), e);
        }
    }

    public int countTodayInbound() {
        return countSql("SELECT COUNT(*) FROM parcel WHERE DATE(inbound_time) = CURDATE()");
    }

    public int countTodayPicked() {
        return countSql("SELECT COUNT(*) FROM parcel WHERE DATE(picked_time) = CURDATE()");
    }

    /** 平均取件时长（小时），只统计已取件的包裹。 */
    public double avgStayHours() {
        String sql = "SELECT AVG(TIMESTAMPDIFF(MINUTE, inbound_time, picked_time)) / 60.0 FROM parcel WHERE status = 'PICKED'";
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Math.round(rs.getDouble(1) * 10) / 10.0 : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("统计取件时长失败：" + e.getMessage(), e);
        }
    }

    /** 把超过 N 小时仍无人取的包裹标记为超时滞留，返回受影响行数。 */
    public int markOverdue(int hours) {
        String sql = "UPDATE parcel SET status = 'OVERDUE' WHERE status = 'IN_STATION' AND inbound_time < DATE_SUB(NOW(), INTERVAL ? HOUR)";
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, hours);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("标记超时失败：" + e.getMessage(), e);
        }
    }

    /** 各驿站统计。 */
    public List<Stats.StationStat> stationStats() {
        String sql = "SELECT station,"
                + " SUM(CASE WHEN status IN ('IN_STATION','PROXY_ASSIGNED','OVERDUE') THEN 1 ELSE 0 END) AS in_st,"
                + " SUM(CASE WHEN status = 'OVERDUE' THEN 1 ELSE 0 END) AS overdue,"
                + " SUM(CASE WHEN status = 'PICKED' THEN 1 ELSE 0 END) AS picked"
                + " FROM parcel GROUP BY station ORDER BY in_st DESC, station";
        List<Stats.StationStat> list = new ArrayList<>();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Stats.StationStat(rs.getString("station"), rs.getInt("in_st"),
                        rs.getInt("overdue"), rs.getInt("picked")));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("统计驿站失败：" + e.getMessage(), e);
        }
        return list;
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

    private Optional<Parcel> queryOne(String sql, String arg) {
        try (Connection c = Db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询包裹失败：" + e.getMessage(), e);
        }
    }

    private List<Parcel> queryList(String sql) {
        List<Parcel> list = new ArrayList<>();
        try (Connection c = Db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("查询包裹列表失败：" + e.getMessage(), e);
        }
        return list;
    }

    static Parcel map(ResultSet rs) throws SQLException {
        Parcel p = new Parcel();
        p.setId(rs.getString("id"));
        p.setTrackingNo(rs.getString("tracking_no"));
        p.setStation(rs.getString("station"));
        p.setShelfNo(rs.getString("shelf_no"));
        p.setReceiverNo(rs.getString("receiver_no"));
        p.setReceiverName(rs.getString("receiver_name"));
        p.setPickupCode(rs.getString("pickup_code"));
        p.setWeight(rs.getDouble("weight"));
        p.setStatus(ParcelStatus.valueOf(rs.getString("status")));
        p.setInboundTime(SqlSupport.dt(rs, "inbound_time"));
        p.setPickedTime(SqlSupport.dt(rs, "picked_time"));
        p.setRemark(rs.getString("remark"));
        return p;
    }
}
