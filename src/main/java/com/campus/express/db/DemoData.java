package com.campus.express.db;

import com.campus.express.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 演示数据：第一次运行时自动写入。
 * 除组长本人（向宇阳）外，其余学生一律用化名；包裹和委托都造得比较多，
 * 学生端“我的包裹 / 代取大厅 / 我的委托”和驿站端列表都能翻两页以上。
 */
public final class DemoData {
    public static final String DEMO_PASSWORD = "123456";

    private static final String[][] STUDENTS = {
            {"2025950244", "向宇阳"},
            {"2025010001", "小王"},
            {"2025010002", "小李"},
            {"2025010003", "小新"},
            {"2025010004", "小张"},
            {"2025010005", "小陈"},
            {"2025010006", "小刘"},
            {"2025010007", "小周"},
            {"2025010008", "小赵"},
    };

    private static final String[] STATIONS = {"南苑菜鸟驿站", "北苑京东驿站", "西苑邮政驿站"};

    /** 向宇阳名下的包裹数（保证“我的包裹”两页） */
    private static final int OWNER_PARCELS = 30;
    /** 其余每个学生名下的包裹数 */
    private static final int OTHER_PARCELS = 7;
    /** 代取大厅里的待接单委托数 */
    private static final int HALL_TASKS = 24;
    /** 向宇阳发布的委托数 */
    private static final int PUBLISHED_TASKS = 10;
    /** 向宇阳接的单：进行中 / 已完成 */
    private static final int ACCEPTED_TASKS = 6;
    private static final int COMPLETED_TASKS = 6;

    private DemoData() {
    }

    public static void seedIfEmpty() {
        try (Connection c = Db.getConnection()) {
            if (count(c, "sys_user") > 0) {
                return;
            }
            String hash = PasswordUtil.hash(DEMO_PASSWORD);
            insertUsers(c, hash);

            List<Object[]> parcels = buildParcels();
            List<Object[]> tasks = buildTasks(parcels);

            insertParcels(c, parcels);
            insertTasks(c, tasks);
            insertLogs(c, parcels);
            System.out.println("[初始化] 已写入演示数据：" + (STUDENTS.length + 2) + " 个账号 / "
                    + parcels.size() + " 个包裹 / " + tasks.size() + " 条委托，密码统一为 " + DEMO_PASSWORD);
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
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            int phone = 1;
            for (String[] student : STUDENTS) {
                ps.setString(1, student[0]);
                ps.setString(2, student[1]);
                ps.setString(3, "STUDENT");
                ps.setString(4, String.format("138000000%02d", phone++));
                ps.setString(5, hash);
                ps.setInt(6, "2025950244".equals(student[0]) ? 100 : 96 + (phone % 5));
                ps.setString(7, "25人工智能二班");
                ps.addBatch();
            }
            ps.setString(1, "W001");
            ps.setString(2, "王站长");
            ps.setString(3, "WORKER");
            ps.setString(4, "13900000001");
            ps.setString(5, hash);
            ps.setInt(6, 100);
            ps.setString(7, "南苑菜鸟驿站");
            ps.addBatch();

            ps.setString(1, "admin");
            ps.setString(2, "系统管理员");
            ps.setString(3, "ADMIN");
            ps.setString(4, "13700000001");
            ps.setString(5, hash);
            ps.setInt(6, 100);
            ps.setString(7, "教务处");
            ps.addBatch();
            ps.executeBatch();
        }
    }

    /** 包裹：向宇阳 30 个，其余 8 人每人 7 个，共 86 个。 */
    private static List<Object[]> buildParcels() {
        List<Object[]> rows = new ArrayList<>();
        int total = OWNER_PARCELS + OTHER_PARCELS * (STUDENTS.length - 1);
        for (int i = 1; i <= total; i++) {
            String[] owner;
            if (i <= OWNER_PARCELS) {
                owner = STUDENTS[0];
            } else {
                owner = STUDENTS[1 + (i - OWNER_PARCELS - 1) % (STUDENTS.length - 1)];
            }
            String station = STATIONS[i % STATIONS.length];
            String prefix = switch (i % 3) {
                case 0 -> "JD";
                case 1 -> "YT";
                default -> "SF";
            };
            String tracking = prefix + String.format("%010d", 8801200000L + i * 97L);
            String shelf = switch (i % 3) {
                case 0 -> "B-" + String.format("%02d", 3 + i % 20);
                case 1 -> "A-" + String.format("%02d", 5 + i % 18);
                default -> "C-" + String.format("%02d", 2 + i % 15);
            };
            String code = String.format("%06d", 100000 + (i * 7919) % 900000);
            double weight = Math.round((0.2 + ((i * 37) % 95) / 10.0) * 100) / 100.0;

            String status;
            Integer pickedHours = null;
            int inboundHours = 1 + (i * 3) % 40;
            if (i % 7 == 0) {
                status = "PICKED";
                pickedHours = Math.max(1, inboundHours - 2);
            } else if (i == 4) {
                status = "OVERDUE";
                inboundHours = 96;
            } else {
                status = "IN_STATION";
            }
            // 备注：约三分之一有内容，其余留空，取值尽量不重复
            String[] remarks = {
                    "易碎品，请轻拿轻放", "两箱牛奶", "文件袋，勿折", "大件，需两人搬", "生鲜，尽快取",
                    "课本一箱", "衣服一包", "雨伞一把", "电子产品，注意防潮", "周末才有人取",
                    "纸箱破损，已拍照", "快递柜放不下", "到付件", "代收点自取", "玻璃杯，易碎",
                    "零食一箱", "鞋盒", "电话联系收件人", "放门口即可", "宿舍楼下自提"
            };
            String remark = (i % 3 == 0) ? remarks[(i / 3) % remarks.length] : "";
            rows.add(new Object[]{
                    String.format("P%06d", i), tracking, station, shelf, owner[0], owner[1], code,
                    weight, status, inboundHours, pickedHours, remark
            });
        }
        return rows;
    }

    /** 委托：代取大厅 24 条、向宇阳发布 10 条、向宇阳接单 12 条（6 进行中、6 已完成）。 */
    private static List<Object[]> buildTasks(List<Object[]> parcels) {
        List<Object[]> tasks = new ArrayList<>();
        Set<String> used = new HashSet<>();
        int seq = 1;

        // 1. 别人的待取包裹 -> 待接单（进代取大厅）
        for (Object[] p : parcels) {
            if (tasks.size() >= HALL_TASKS) {
                break;
            }
            if (!"2025950244".equals(p[4]) && "IN_STATION".equals(p[8]) && !used.contains(p[0])) {
                used.add((String) p[0]);
                String[] notes = {"下课顺路带一下", "着急用，1 小时内送到", "在图书馆门口交接", "帮我放到快递柜",
                        "下雨了，麻烦带把伞", "联系不上就打我电话", "中午十二点前都行", "放宿舍门口就好"};
                tasks.add(taskRow(seq++, p, (String) p[4], null, "WAITING",
                        notes[seq % notes.length], 2L, null, null));
            }
        }

        // 2. 向宇阳自己的待取包裹 -> 他自己发布的委托
        int published = 0;
        for (Object[] p : parcels) {
            if (published >= PUBLISHED_TASKS) {
                break;
            }
            if ("2025950244".equals(p[4]) && "IN_STATION".equals(p[8]) && !used.contains(p[0])) {
                used.add((String) p[0]);
                published++;
                tasks.add(taskRow(seq++, p, "2025950244", null, "WAITING",
                        "送到 5 号宿舍楼 302", 3L + published, null, null));
            }
        }

        // 3. 向宇阳接别人的单：进行中（包裹变代取中）与已完成（包裹已取件）
        int accepted = 0;
        int completed = 0;
        for (Object[] p : parcels) {
            if (accepted >= ACCEPTED_TASKS && completed >= COMPLETED_TASKS) {
                break;
            }
            if ("2025950244".equals(p[4]) || !"IN_STATION".equals(p[8]) || used.contains(p[0])) {
                continue;
            }
            used.add((String) p[0]);
            if (accepted < ACCEPTED_TASKS) {
                accepted++;
                p[8] = "PROXY_ASSIGNED";
                tasks.add(taskRow(seq++, p, (String) p[4], "2025950244", "ACCEPTED",
                        "麻烦中午送到菜鸟驿站门口", 1L + accepted, 0.5, null));
            } else {
                completed++;
                p[8] = "PICKED";
                p[9] = 26;
                p[10] = 24;
                tasks.add(taskRow(seq++, p, (String) p[4], "2025950244", "COMPLETED",
                        "下午上课前要", 51L, 50.0, 48.0));
            }
        }
        return tasks;
    }

    private static Object[] taskRow(int seq, Object[] parcel, String publisher, String taker, String status,
                                    String note, long createHoursAgo, Double acceptHoursAgo, Double finishHoursAgo) {
        String[] feeTypes = {"标准代取", "加急代取", "大件代取"};
        String feeType = feeTypes[seq % feeTypes.length];
        double weight = (Double) parcel[7];
        double base = 3.0 + weight * 0.5;
        double reward = switch (feeType) {
            case "加急代取" -> Math.round((base * 1.5 + 2.0) * 10) / 10.0;
            case "大件代取" -> Math.round((base + (weight > 5 ? 2.0 : 0)) * 10) / 10.0;
            default -> Math.round(base * 10) / 10.0;
        };
        return new Object[]{
                String.format("T%05d", seq), parcel[0], parcel[1], publisher, taker, feeType, reward,
                status, note, createHoursAgo, acceptHoursAgo, finishHoursAgo
        };
    }

    private static void insertParcels(Connection c, List<Object[]> rows) throws SQLException {
        String sql = "INSERT INTO parcel (id, tracking_no, station, shelf_no, receiver_no, receiver_name, pickup_code, weight, status, inbound_time, picked_time, remark) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] r : rows) {
                ps.setString(1, (String) r[0]);
                ps.setString(2, (String) r[1]);
                ps.setString(3, (String) r[2]);
                ps.setString(4, (String) r[3]);
                ps.setString(5, (String) r[4]);
                ps.setString(6, (String) r[5]);
                ps.setString(7, (String) r[6]);
                ps.setDouble(8, (Double) r[7]);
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

    private static void insertTasks(Connection c, List<Object[]> tasks) throws SQLException {
        String sql = "INSERT INTO pickup_task (id, parcel_id, tracking_no, publisher_no, taker_no, fee_type, reward, status, note, create_time, accept_time, finish_time) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] t : tasks) {
                ps.setString(1, (String) t[0]);
                ps.setString(2, (String) t[1]);
                ps.setString(3, (String) t[2]);
                ps.setString(4, (String) t[3]);
                if (t[4] == null) {
                    ps.setNull(5, java.sql.Types.VARCHAR);
                } else {
                    ps.setString(5, (String) t[4]);
                }
                ps.setString(6, (String) t[5]);
                ps.setDouble(7, (Double) t[6]);
                ps.setString(8, (String) t[7]);
                ps.setString(9, (String) t[8]);
                LocalDateTime now = LocalDateTime.now();
                ps.setTimestamp(10, Timestamp.valueOf(now.minusHours(((Number) t[9]).longValue())));
                if (t[10] == null) {
                    ps.setNull(11, java.sql.Types.TIMESTAMP);
                } else {
                    ps.setTimestamp(11, Timestamp.valueOf(now.minusMinutes(Math.round(((Number) t[10]).doubleValue() * 60))));
                }
                if (t[11] == null) {
                    ps.setNull(12, java.sql.Types.TIMESTAMP);
                } else {
                    ps.setTimestamp(12, Timestamp.valueOf(now.minusHours(((Number) t[11]).longValue())));
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void insertLogs(Connection c, List<Object[]> parcels) throws SQLException {
        String sql = "INSERT INTO op_log (op_time, actor, action, detail) VALUES (?,?,?,?)";
        List<Object[]> logs = new ArrayList<>();
        for (int i = 0; i < Math.min(10, parcels.size()); i++) {
            Object[] p = parcels.get(i);
            logs.add(new Object[]{"W001", "包裹入库", p[0] + " " + p[1] + " -> " + p[2] + "，取件码 " + p[6], 2 + i * 4});
        }
        logs.add(new Object[]{"2025010001", "发布代取", "T00001 待接单，酬金见列表", 3});
        logs.add(new Object[]{"2025010002", "发布代取", "T00002 待接单，酬金见列表", 2});
        logs.add(new Object[]{"2025950244", "发布代取", "自己发布的委托", 2});
        logs.add(new Object[]{"2025950244", "接单", "T00036 已接单", 1});
        logs.add(new Object[]{"2025950244", "完成代取", "T00042 已送达，信誉分 +2", 48});
        logs.add(new Object[]{"2025010005", "完成代取", "T00030 已送达", 28});

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (Object[] r : logs) {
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
