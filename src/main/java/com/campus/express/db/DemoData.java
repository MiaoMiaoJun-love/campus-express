package com.campus.express.db;

import com.campus.express.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * 演示数据：第一次运行时（用户表为空）自动写入账号和几个包裹，
 * 这样装好数据库直接点运行就能看到界面有数据，不用手动录。
 */
public final class DemoData {
    /** 所有演示账号的密码统一是 123456 */
    public static final String DEMO_PASSWORD = "123456";

    private DemoData() {
    }

    public static void seedIfEmpty() {
        try (Connection c = Db.getConnection()) {
            if (count(c, "sys_user") > 0) {
                return;
            }
            String hash = PasswordUtil.hash(DEMO_PASSWORD);
            insertUsers(c, hash);
            insertParcels(c);
            insertTasks(c);
            insertLogs(c);
            System.out.println("[初始化] 已写入演示数据：9 个账号 / 11 个包裹 / 6 条委托 / 9 条日志，密码统一为 " + DEMO_PASSWORD);
        } catch (SQLException e) {
            throw new IllegalStateException("写入演示数据失败：" + e.getMessage(), e);
        }
    }

    private static int count(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM " + table);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void insertUsers(Connection c, String hash) throws SQLException {
        String sql = "INSERT INTO sys_user (user_no, name, role, phone, password_hash, credit, org) VALUES (?,?,?,?,?,?,?)";
        Object[][] rows = {
                {"2025950201", "蔡家平", "STUDENT", "13800000001", 100, "25人工智能二班"},
                {"2025950202", "陈琴", "STUDENT", "13800000002", 100, "25人工智能二班"},
                {"2025950203", "陈鑫", "STUDENT", "13800000003", 100, "25人工智能二班"},
                {"2025950204", "程心怡", "STUDENT", "13800000004", 98, "25人工智能二班"},
                {"2025950205", "蒋淑怡", "STUDENT", "13800000005", 100, "25人工智能二班"},
                {"2025950206", "蒋双霜", "STUDENT", "13800000006", 100, "25人工智能二班"},
                {"2025950244", "向宇阳", "STUDENT", "13800000007", 100, "25人工智能二班"},
                {"W001", "王站长", "WORKER", "13900000001", 100, "南苑菜鸟驿站"},
                {"admin", "系统管理员", "ADMIN", "13700000001", 100, "教务处"},
        };
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] r : rows) {
                ps.setString(1, (String) r[0]);
                ps.setString(2, (String) r[1]);
                ps.setString(3, (String) r[2]);
                ps.setString(4, (String) r[3]);
                ps.setString(5, hash);
                ps.setInt(6, (Integer) r[4]);
                ps.setString(7, (String) r[5]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertParcels(Connection c) throws SQLException {
        String sql = "INSERT INTO parcel (id, tracking_no, station, shelf_no, receiver_no, receiver_name, pickup_code, weight, status, inbound_time, picked_time, remark) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        Object[][] rows = {
                {"P000001", "YT8801200135", "南苑菜鸟驿站", "A-12", "2025950203", "陈鑫", "315820", 1.2, "IN_STATION", 3, null, "易碎品"},
                {"P000002", "SF9902456711", "南苑菜鸟驿站", "A-15", "2025950204", "程心怡", "742195", 0.8, "IN_STATION", 20, null, null},
                {"P000003", "JD5509821140", "北苑京东驿站", "B-03", "2025950205", "蒋淑怡", "908341", 5.6, "IN_STATION", 30, null, "大件，需两人搬"},
                {"P000004", "ZT1100239987", "南苑菜鸟驿站", "A-08", "2025950201", "蔡家平", "660174", 2.1, "IN_STATION", 90, null, "已滞留 3 天"},
                {"P000005", "YT8801200998", "西苑邮政驿站", "C-21", "2025950202", "陈琴", "221933", 0.5, "PICKED", 50, 48, null},
                {"P000006", "SF9902450099", "北苑京东驿站", "B-07", "2025950206", "蒋双霜", "587612", 1.9, "PICKED", 8, 6, null},
                {"P000007", "YT8801200777", "南苑菜鸟驿站", "A-05", "2025950203", "陈鑫", "483921", 3.2, "IN_STATION", 6, null, "两箱牛奶"},
                {"P000008", "JD5509820011", "北苑京东驿站", "B-11", "2025950203", "陈鑫", "771204", 0.6, "PICKED", 30, 28, null},
                {"P000009", "ZT1100239888", "西苑邮政驿站", "C-03", "2025950205", "蒋淑怡", "536470", 1.5, "IN_STATION", 12, null, "文件袋"},
                {"P000010", "YT8801200555", "南苑菜鸟驿站", "A-18", "2025950244", "向宇阳", "624810", 1.8, "IN_STATION", 5, null, "课本一箱"},
                {"P000011", "SF9902451234", "北苑京东驿站", "B-15", "2025950244", "向宇阳", "390275", 0.9, "PICKED", 26, 24, null},
        };
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] r : rows) {
                ps.setString(1, (String) r[0]);
                ps.setString(2, (String) r[1]);
                ps.setString(3, (String) r[2]);
                ps.setString(4, (String) r[3]);
                ps.setString(5, (String) r[4]);
                ps.setString(6, (String) r[5]);
                ps.setString(7, (String) r[6]);
                ps.setDouble(8, ((Number) r[7]).doubleValue());
                ps.setString(9, (String) r[8]);
                LocalDateTime inbound = LocalDateTime.now().minusHours(((Number) r[9]).longValue());
                ps.setTimestamp(10, Timestamp.valueOf(inbound));
                if (r[10] == null) {
                    ps.setNull(11, java.sql.Types.TIMESTAMP);
                } else {
                    ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.now().minusHours(((Number) r[10]).longValue())));
                }
                ps.setString(12, (String) r[11]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertTasks(Connection c) throws SQLException {
        String sql = "INSERT INTO pickup_task (id, parcel_id, tracking_no, publisher_no, taker_no, fee_type, reward, status, note, create_time, accept_time, finish_time) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            // 待接单：程心怡的包裹，标准计费
            ps.setString(1, "T00001");
            ps.setString(2, "P000002");
            ps.setString(3, "SF9902456711");
            ps.setString(4, "2025950204");
            ps.setNull(5, java.sql.Types.VARCHAR);
            ps.setString(6, "标准代取");
            ps.setDouble(7, 3.4);
            ps.setString(8, "WAITING");
            ps.setString(9, "麻烦送到 3 号宿舍楼下");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusHours(2)));
            ps.setNull(11, java.sql.Types.TIMESTAMP);
            ps.setNull(12, java.sql.Types.TIMESTAMP);
            ps.addBatch();

            // 已完成：陈琴的包裹，已由陈鑫代取
            ps.setString(1, "T00002");
            ps.setString(2, "P000005");
            ps.setString(3, "YT8801200998");
            ps.setString(4, "2025950202");
            ps.setString(5, "2025950203");
            ps.setString(6, "加急代取");
            ps.setString(6, "加急代取");
            ps.setDouble(7, 6.9);
            ps.setString(8, "COMPLETED");
            ps.setString(9, "下午上课前要");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusHours(51)));
            ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.now().minusHours(50)));
            ps.setTimestamp(12, Timestamp.valueOf(LocalDateTime.now().minusHours(48)));
            ps.addBatch();

            // 待接单：蒋淑怡的包裹，加急
            ps.setString(1, "T00003");
            ps.setString(2, "P000009");
            ps.setString(3, "ZT1100239888");
            ps.setString(4, "2025950205");
            ps.setNull(5, java.sql.Types.VARCHAR);
            ps.setString(6, "加急代取");
            ps.setDouble(7, 7.6);
            ps.setString(8, "WAITING");
            ps.setString(9, "着急用，1 小时内送到 2 号楼");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusMinutes(40)));
            ps.setNull(11, java.sql.Types.TIMESTAMP);
            ps.setNull(12, java.sql.Types.TIMESTAMP);
            ps.addBatch();

            // 已完成：陈鑫自己发布的，由蒋淑怡代取
            ps.setString(1, "T00004");
            ps.setString(2, "P000008");
            ps.setString(3, "JD5509820011");
            ps.setString(4, "2025950203");
            ps.setString(5, "2025950205");
            ps.setString(6, "标准代取");
            ps.setDouble(7, 3.3);
            ps.setString(8, "COMPLETED");
            ps.setString(9, "放宿舍门口就行");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusHours(30)));
            ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.now().minusHours(29)));
            ps.setTimestamp(12, Timestamp.valueOf(LocalDateTime.now().minusHours(28)));
            ps.addBatch();

            // 待接单：向宇阳自己发布的（演示「我发布的委托」）
            ps.setString(1, "T00005");
            ps.setString(2, "P000010");
            ps.setString(3, "YT8801200555");
            ps.setString(4, "2025950244");
            ps.setNull(5, java.sql.Types.VARCHAR);
            ps.setString(6, "标准代取");
            ps.setDouble(7, 3.9);
            ps.setString(8, "WAITING");
            ps.setString(9, "帮我带到 5 号宿舍楼 302");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusMinutes(30)));
            ps.setNull(11, java.sql.Types.TIMESTAMP);
            ps.setNull(12, java.sql.Types.TIMESTAMP);
            ps.addBatch();

            // 已完成：向宇阳接的单（演示「我接的委托」）
            ps.setString(1, "T00006");
            ps.setString(2, "P000006");
            ps.setString(3, "SF9902450099");
            ps.setString(4, "2025950206");
            ps.setString(5, "2025950244");
            ps.setString(6, "标准代取");
            ps.setDouble(7, 4.0);
            ps.setString(8, "COMPLETED");
            ps.setString(9, "下课顺路带一下");
            ps.setTimestamp(10, Timestamp.valueOf(LocalDateTime.now().minusHours(8)));
            ps.setTimestamp(11, Timestamp.valueOf(LocalDateTime.now().minusHours(7)));
            ps.setTimestamp(12, Timestamp.valueOf(LocalDateTime.now().minusHours(6)));
            ps.addBatch();
            ps.executeBatch();
        }
    }

    private static void insertLogs(Connection c) throws SQLException {
        String sql = "INSERT INTO op_log (op_time, actor, action, detail) VALUES (?,?,?,?)";
        Object[][] rows = {
                {"W001", "包裹入库", "P000001 YT8801200135 -> 南苑菜鸟驿站，取件码 315820", 3},
                {"W001", "包裹入库", "P000007 YT8801200777 -> 南苑菜鸟驿站，取件码 483921", 6},
                {"W001", "包裹入库", "P000010 YT8801200555 -> 南苑菜鸟驿站，取件码 624810", 5},
                {"2025950204", "发布代取", "T00001 运单 SF9902456711，酬金 3.4 元", 2},
                {"2025950205", "发布代取", "T00003 运单 ZT1100239888，酬金 7.6 元", 1},
                {"2025950203", "接单", "T00002（陈鑫 接单，酬金 6.9 元）", 50},
                {"2025950203", "完成代取", "T00002 已送达，酬金 6.9 元，信誉分 +2", 48},
                {"2025950244", "发布代取", "T00005 运单 YT8801200555，酬金 3.9 元", 1},
                {"2025950244", "完成代取", "T00006 已送达，酬金 4.0 元，信誉分 +2", 6},
        };
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] r : rows) {
                ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minusHours(((Number) r[3]).longValue())));
                ps.setString(2, (String) r[0]);
                ps.setString(3, (String) r[1]);
                ps.setString(4, (String) r[2]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
}
