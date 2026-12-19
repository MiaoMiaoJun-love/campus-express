package com.campus.express.service;

import com.campus.express.exception.BusinessException;
import com.campus.express.model.OpLog;
import com.campus.express.model.Parcel;
import com.campus.express.model.ParcelStatus;
import com.campus.express.model.PickupTask;
import com.campus.express.model.Role;
import com.campus.express.model.Stats;
import com.campus.express.model.TaskStatus;
import com.campus.express.model.User;
import com.campus.express.repo.JdbcLogRepository;
import com.campus.express.repo.JdbcParcelRepository;
import com.campus.express.repo.JdbcTaskRepository;
import com.campus.express.repo.JdbcUserRepository;
import com.campus.express.service.fee.FeeStrategies;
import com.campus.express.service.fee.PickupFeeStrategy;
import com.campus.express.util.Ids;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 业务核心（Service 层）：入库、核销、发布/接单/完成代取、统计。
 * 所有状态流转规则都集中在这里，界面只负责收集参数和展示结果。
 */
public class ExpressService {
    /** 超过多少小时算超时滞留 */
    public static final int OVERDUE_HOURS = 48;

    private final JdbcParcelRepository parcels = new JdbcParcelRepository();
    private final JdbcTaskRepository tasks = new JdbcTaskRepository();
    private final JdbcUserRepository users = new JdbcUserRepository();
    private final JdbcLogRepository logs = new JdbcLogRepository();
    private final FeeStrategies fees = new FeeStrategies();
    private final List<StationListener> listeners = new CopyOnWriteArrayList<>();

    public void addListener(StationListener listener) {
        listeners.add(listener);
    }

    private void fire(String message) {
        for (StationListener l : listeners) {
            l.onEvent(message);
        }
    }

    private void log(String actor, String action, String detail) {
        logs.append(new OpLog(actor, action, detail));
        fire(action + "：" + detail);
    }

    // ------------------------------------------------------------------ 入库

    /** 驿站入库：校验运单号、生成唯一取件码、落库。 */
    public Parcel inbound(String trackingNo, String station, String shelfNo,
                          String receiverNo, double weight, String remark, String operator) {
        String tracking = require(trackingNo, "运单号");
        String stationName = require(station, "驿站");
        String receiver = require(receiverNo, "收件人学号");
        if (weight <= 0) {
            throw new BusinessException("重量必须大于 0");
        }
        if (parcels.findByTracking(tracking).isPresent()) {
            throw new BusinessException("运单号 " + tracking + " 已经入库，请勿重复登记");
        }
        String receiverName = users.findNameByNo(receiver);
        if (receiverName == null) {
            throw new BusinessException("收件人学号不存在：" + receiver + "（请先让学生注册）");
        }

        Parcel p = new Parcel();
        p.setId(Ids.parcelId(parcels.nextSeq()));
        p.setTrackingNo(tracking);
        p.setStation(stationName);
        p.setShelfNo(shelfNo == null ? "" : shelfNo.trim());
        p.setReceiverNo(receiver);
        p.setReceiverName(receiverName);
        p.setPickupCode(newUniquePickupCode());
        p.setWeight(weight);
        p.setStatus(ParcelStatus.IN_STATION);
        p.setInboundTime(LocalDateTime.now());
        p.setRemark(remark == null ? "" : remark.trim());
        parcels.save(p);

        log(operator, "包裹入库", p.getId() + " " + tracking + " -> " + stationName + "，取件码 " + p.getPickupCode());
        return p;
    }

    private String newUniquePickupCode() {
        for (int i = 0; i < 30; i++) {
            String code = Ids.pickupCode();
            if (!parcels.pickupCodeExists(code)) {
                return code;
            }
        }
        throw new BusinessException("取件码生成冲突，请重试");
    }

    // ------------------------------------------------------------------ 核销

    /** 驿站核销出库：输入取件码或运单号。若该包裹有进行中的代取委托，一并完成。 */
    public Parcel checkout(String codeOrTracking, String operator) {
        String key = require(codeOrTracking, "取件码或运单号");
        Parcel p = parcels.findByCodeOrTracking(key)
                .orElseThrow(() -> new BusinessException("没有找到取件码 / 运单号：" + key));
        if (p.getStatus() == ParcelStatus.PICKED) {
            throw new BusinessException("该包裹已于 " + p.getPickedTime() + " 取件，请勿重复核销");
        }
        if (p.getStatus() == ParcelStatus.RETURNED) {
            throw new BusinessException("该包裹已退回，不能出库");
        }
        p.transitionTo(ParcelStatus.PICKED);
        p.setPickedTime(LocalDateTime.now());
        parcels.save(p);

        tasks.findActiveByParcel(p.getId()).ifPresent(task -> {
            task.setStatus(TaskStatus.COMPLETED);
            task.setFinishTime(LocalDateTime.now());
            tasks.save(task);
            if (task.getTakerNo() != null) {
                users.findById(task.getTakerNo()).ifPresent(taker -> {
                    taker.changeCredit(2);
                    users.save(taker);
                });
            }
        });

        log(operator, "取件核销", p.getTrackingNo() + " 已出库（取件码 " + p.getPickupCode() + "）");
        return p;
    }

    /** 批量标记超时滞留，返回本次标记数量。 */
    public int markOverdue(String operator) {
        int n = parcels.markOverdue(OVERDUE_HOURS);
        if (n > 0) {
            log(operator, "超时标记", "共 " + n + " 个包裹超过 " + OVERDUE_HOURS + " 小时未取，已标记为超时滞留");
        }
        return n;
    }

    // ------------------------------------------------------------------ 代取

    /** 学生为自己的包裹发布代取委托，酬金由计费策略算出来。 */
    public PickupTask publishTask(String publisherNo, String parcelId, String feeType, String note) {
        Parcel p = parcels.findById(parcelId)
                .orElseThrow(() -> new BusinessException("包裹不存在：" + parcelId));
        if (!p.getReceiverNo().equals(publisherNo)) {
            throw new BusinessException("只能为自己的包裹发布代取");
        }
        if (!p.getStatus().isWaiting()) {
            throw new BusinessException("包裹当前状态为「" + p.getStatus().label() + "」，不能发布代取");
        }
        tasks.findActiveByParcel(parcelId).ifPresent(t -> {
            throw new BusinessException("该包裹已有进行中的委托（" + t.getId() + "）");
        });
        PickupFeeStrategy strategy = fees.get(feeType);

        PickupTask task = new PickupTask();
        task.setId(Ids.taskId(tasks.nextSeq()));
        task.setParcelId(p.getId());
        task.setTrackingNo(p.getTrackingNo());
        task.setPublisherNo(publisherNo);
        task.setFeeType(strategy.name());
        task.setReward(strategy.calculate(p));
        task.setStatus(TaskStatus.WAITING);
        task.setNote(note == null ? "" : note.trim());
        task.setCreateTime(LocalDateTime.now());
        tasks.save(task);

        log(publisherNo, "发布代取", task.getId() + " 运单 " + p.getTrackingNo() + "，酬金 " + task.getReward() + " 元");
        return task;
    }

    /** 抢单：把委托变成已接单，包裹进入「代取中」。 */
    public PickupTask acceptTask(String takerNo, String taskId) {
        PickupTask task = tasks.findById(taskId)
                .orElseThrow(() -> new BusinessException("委托不存在：" + taskId));
        if (task.getStatus() != TaskStatus.WAITING) {
            throw new BusinessException("该委托当前状态为「" + task.getStatus().label() + "」，不能接单");
        }
        if (task.getPublisherNo().equals(takerNo)) {
            throw new BusinessException("不能接自己发布的委托");
        }
        User taker = users.findById(takerNo)
                .orElseThrow(() -> new BusinessException("接单人不存在"));
        if (taker.role() != Role.STUDENT) {
            throw new BusinessException("只有学生可以接单");
        }
        Parcel p = parcels.findById(task.getParcelId())
                .orElseThrow(() -> new BusinessException("委托对应的包裹不存在"));
        p.transitionTo(ParcelStatus.PROXY_ASSIGNED);
        parcels.save(p);

        task.setStatus(TaskStatus.ACCEPTED);
        task.setTakerNo(takerNo);
        task.setAcceptTime(LocalDateTime.now());
        tasks.save(task);

        log(takerNo, "接单", task.getId() + "（" + taker.getName() + " 接单，酬金 " + task.getReward() + " 元）");
        return task;
    }

    /** 代取人确认送达：委托完成，包裹变已取件，信誉分 +2。 */
    public PickupTask completeTask(String takerNo, String taskId) {
        PickupTask task = tasks.findById(taskId)
                .orElseThrow(() -> new BusinessException("委托不存在：" + taskId));
        if (task.getStatus() != TaskStatus.ACCEPTED) {
            throw new BusinessException("只有「已接单」的委托才能确认送达");
        }
        if (!takerNo.equals(task.getTakerNo())) {
            throw new BusinessException("只有接单人可以确认送达");
        }
        Parcel p = parcels.findById(task.getParcelId())
                .orElseThrow(() -> new BusinessException("委托对应的包裹不存在"));
        if (p.getStatus() != ParcelStatus.PICKED) {
            p.transitionTo(ParcelStatus.PICKED);
            p.setPickedTime(LocalDateTime.now());
            parcels.save(p);
        }
        task.setStatus(TaskStatus.COMPLETED);
        task.setFinishTime(LocalDateTime.now());
        tasks.save(task);

        users.findById(takerNo).ifPresent(taker -> {
            taker.changeCredit(2);
            users.save(taker);
        });
        log(takerNo, "完成代取", task.getId() + " 已送达，酬金 " + task.getReward() + " 元，信誉分 +2");
        return task;
    }

    /** 取消委托：发布人或接单人都能取消，包裹回到站内待取。 */
    public void cancelTask(String actorNo, String taskId, String reason) {
        PickupTask task = tasks.findById(taskId)
                .orElseThrow(() -> new BusinessException("委托不存在：" + taskId));
        if (!task.getStatus().isActive()) {
            throw new BusinessException("该委托当前状态为「" + task.getStatus().label() + "」，不能取消");
        }
        boolean isPublisher = actorNo.equals(task.getPublisherNo());
        boolean isTaker = actorNo.equals(task.getTakerNo());
        if (!isPublisher && !isTaker) {
            throw new BusinessException("只有发布人或接单人可以取消");
        }
        parcels.findById(task.getParcelId()).ifPresent(p -> {
            if (p.getStatus() == ParcelStatus.PROXY_ASSIGNED) {
                p.transitionTo(ParcelStatus.IN_STATION);
                parcels.save(p);
            }
        });
        task.setStatus(TaskStatus.CANCELLED);
        task.setFinishTime(LocalDateTime.now());
        tasks.save(task);

        users.findById(actorNo).ifPresent(u -> {
            u.changeCredit(-3);
            users.save(u);
        });
        log(actorNo, "取消委托", task.getId() + "，原因：" + (reason == null || reason.isBlank() ? "未填写" : reason) + "，信誉分 -3");
    }

    // ------------------------------------------------------------------ 查询

    public List<Parcel> myParcels(String receiverNo) {
        return parcels.findByReceiver(receiverNo);
    }

    /**
     * 抢单大厅：返回所有待接单的委托，包括当前账号自己发布的。
     * 自己发布的委托可以在这里看到进度，但接单时 {@link #acceptTask} 会拦截本人接单。
     */
    public List<PickupTask> hallTasks(String myNo) {
        return tasks.findWaiting().stream()
                .sorted((a, b) -> Double.compare(b.getReward(), a.getReward()))
                .toList();
    }

    public List<PickupTask> myPublishedTasks(String myNo) {
        return tasks.findByPublisher(myNo);
    }

    public List<PickupTask> myAcceptedTasks(String myNo) {
        return tasks.findByTaker(myNo);
    }

    public double estimateReward(Parcel parcel, String feeType) {
        return fees.get(feeType).calculate(parcel);
    }

    public String[] feeTypeNames() {
        return fees.names();
    }

    public Stats stats() {
        Stats s = new Stats();
        s.inStation = parcels.countByStatus(ParcelStatus.IN_STATION, ParcelStatus.OVERDUE, ParcelStatus.PROXY_ASSIGNED);
        s.overdue = parcels.countByStatus(ParcelStatus.OVERDUE);
        s.todayInbound = parcels.countTodayInbound();
        s.todayPicked = parcels.countTodayPicked();
        s.waitingTasks = tasks.countByStatus(TaskStatus.WAITING);
        s.activeTasks = tasks.countByStatus(TaskStatus.ACCEPTED);
        s.completedTasks = tasks.countByStatus(TaskStatus.COMPLETED);
        s.totalParcels = parcels.count();
        s.totalUsers = users.count();
        s.avgStayHours = parcels.avgStayHours();
        s.stationStats.addAll(parcels.stationStats());
        return s;
    }

    private static String require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessException("请填写" + field);
        }
        return value.trim();
    }

    public JdbcParcelRepository parcels() {
        return parcels;
    }

    public JdbcTaskRepository tasks() {
        return tasks;
    }

    public JdbcUserRepository users() {
        return users;
    }

    public JdbcLogRepository logs() {
        return logs;
    }
}
