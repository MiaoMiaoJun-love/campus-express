package com.campus.express.model;

import java.util.ArrayList;
import java.util.List;

/** 统计面板的数据载体：一次查询把首页指标全算好。 */
public class Stats {
    /** 站内待取（含超时） */
    public int inStation;
    /** 超时滞留 */
    public int overdue;
    /** 今日入库 */
    public int todayInbound;
    /** 今日出库 */
    public int todayPicked;
    /** 待接单委托 */
    public int waitingTasks;
    /** 进行中委托（已接单未完成） */
    public int activeTasks;
    /** 已完成委托 */
    public int completedTasks;
    /** 包裹总量 */
    public int totalParcels;
    /** 用户总数 */
    public int totalUsers;
    /** 平均取件时长（小时） */
    public double avgStayHours;

    public final List<StationStat> stationStats = new ArrayList<>();

    /** 每个驿站的一行统计。 */
    public static class StationStat {
        public final String station;
        public final int inStation;
        public final int overdue;
        public final int picked;

        public StationStat(String station, int inStation, int overdue, int picked) {
            this.station = station;
            this.inStation = inStation;
            this.overdue = overdue;
            this.picked = picked;
        }
    }
}
