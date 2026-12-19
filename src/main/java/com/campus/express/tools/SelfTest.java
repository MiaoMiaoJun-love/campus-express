package com.campus.express.tools;

import com.campus.express.db.Db;
import com.campus.express.db.DbInitializer;
import com.campus.express.exception.BusinessException;
import com.campus.express.model.Parcel;
import com.campus.express.model.ParcelStatus;
import com.campus.express.model.PickupTask;
import com.campus.express.model.Stats;
import com.campus.express.model.TaskStatus;
import com.campus.express.model.User;
import com.campus.express.service.AuthService;
import com.campus.express.service.ExpressService;

/**
 * 业务自测（可选）：不打开界面，直接验证「入库 -> 发布代取 -> 接单 -> 完成 -> 核销 -> 统计」整条链路。
 * 运行：java -cp "out/production/campus-express;lib/mysql-connector-j-9.1.0.jar" com.campus.express.tools.SelfTest
 */
public final class SelfTest {
    private static int passed;
    private static int failed;

    private SelfTest() {
    }

    public static void main(String[] args) {
        System.out.println("连接目标：" + Db.describe());
        String error = Db.check();
        if (error != null) {
            System.out.println("✗ " + error);
            System.exit(1);
        }
        DbInitializer.prepare();
        System.out.println("数据库与表已就绪\n");

        AuthService auth = new AuthService();
        ExpressService service = new ExpressService();
        service.addListener(msg -> System.out.println("    [事件] " + msg));

        // 1. 登录
        User student = auth.login("2025950244", "123456");
        check("学生登录成功", student.getName().equals("向宇阳"));
        User worker = auth.login("W001", "123456");
        check("工作人员登录成功", worker.getName().equals("王站长"));
        check("错误密码被拦截", throwsBusiness(() -> auth.login("2025950244", "wrong")));

        // 2. 入库 + 重复运单号拦截
        String tracking = "TEST" + System.currentTimeMillis();
        Parcel parcel = service.inbound(tracking, "南苑菜鸟驿站", "A-99", "2025010002", 2.5, "自测包裹", "W001");
        check("入库成功并生成 6 位取件码", parcel.getPickupCode() != null && parcel.getPickupCode().matches("\\d{6}"));
        check("包裹初始状态为站内待取", parcel.getStatus() == ParcelStatus.IN_STATION);
        check("重复运单号被拦截", throwsBusiness(() -> service.inbound(tracking, "南苑菜鸟驿站", "A-99", "2025010002", 1.0, "", "W001")));

        // 3. 发布代取（标准计费：3 + 2.5*0.5 = 4.3），发布人是小李 2025010002
        PickupTask task = service.publishTask("2025010002", parcel.getId(), "标准代取", "送到 5 号楼");
        check("发布代取成功", task.getStatus() == TaskStatus.WAITING);
        check("酬金按标准策略计算为 4.3", Math.abs(task.getReward() - 4.3) < 0.001);
        check("同一包裹不能重复发布", throwsBusiness(() -> service.publishTask("2025010002", parcel.getId(), "标准代取", "")));
        check("代取大厅能看到自己发布的委托", service.hallTasks("2025010002").stream().anyMatch(t -> t.getId().equals(task.getId())));
        check("不能给自己的包裹接单", throwsBusiness(() -> service.acceptTask("2025010002", task.getId())));

        // 4. 接单 -> 包裹进入代取中
        service.acceptTask("2025010001", task.getId());
        Parcel afterAccept = service.parcels().findById(parcel.getId()).orElseThrow();
        check("接单后包裹状态变为代取中", afterAccept.getStatus() == ParcelStatus.PROXY_ASSIGNED);
        check("接单后委托状态为已接单", service.tasks().findById(task.getId()).orElseThrow().getStatus() == TaskStatus.ACCEPTED);

        // 5. 确认送达 -> 包裹已取件 + 信誉分 +2
        int creditBefore = service.users().findById("2025010001").orElseThrow().getCredit();
        service.completeTask("2025010001", task.getId());
        Parcel afterDone = service.parcels().findById(parcel.getId()).orElseThrow();
        check("完成后包裹已取件", afterDone.getStatus() == ParcelStatus.PICKED);
        check("代取人信誉分 +2", service.users().findById("2025010001").orElseThrow().getCredit() == creditBefore + 2);

        // 6. 驿站核销（另建一个包裹，保证走核销与重复核销两条断言）
        String checkoutTracking = "TESTC" + System.currentTimeMillis();
        Parcel toCheckout = service.inbound(checkoutTracking, "北苑京东驿站", "B-01", "2025010005", 1.0, "自测核销", "W001");
        service.checkout(toCheckout.getTrackingNo(), "W001");
        check("核销后包裹已取件", service.parcels().findById(toCheckout.getId())
                .orElseThrow().getStatus() == ParcelStatus.PICKED);
        check("重复核销被拦截", throwsBusiness(() -> service.checkout(toCheckout.getTrackingNo(), "W001")));

        // 7. 超时标记
        int overdue = service.markOverdue("W001");
        check("超时标记执行成功（本次标记 " + overdue + " 个）", true);

        // 8. 统计
        Stats stats = service.stats();
        System.out.println("\n统计：站内待取=" + stats.inStation + "，超时=" + stats.overdue
                + "，今日入库=" + stats.todayInbound + "，今日出库=" + stats.todayPicked
                + "，待接单=" + stats.waitingTasks + "，已完成委托=" + stats.completedTasks
                + "，平均取件时长=" + stats.avgStayHours + "h");
        for (Stats.StationStat ss : stats.stationStats) {
            System.out.println("    " + ss.station + "：站内 " + ss.inStation + "，超时 " + ss.overdue + "，已取 " + ss.picked);
        }
        check("统计返回各驿站数据", !stats.stationStats.isEmpty());

        System.out.println("\n结果：通过 " + passed + " 项，失败 " + failed + " 项");
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("✓ " + name);
        } else {
            failed++;
            System.out.println("✗ " + name);
        }
    }

    private static boolean throwsBusiness(Runnable action) {
        try {
            action.run();
            return false;
        } catch (BusinessException e) {
            return true;
        }
    }
}
