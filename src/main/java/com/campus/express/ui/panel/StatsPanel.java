package com.campus.express.ui.panel;

import com.campus.express.model.Stats;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;

/** 驿站 / 管理员：数据统计。上面指标卡，下面各驿站明细。 */
public class StatsPanel extends BasePanel {
    private final JPanel metrics = new JPanel(new GridLayout(2, 4, 12, 12));
    private final DefaultTableModel stationModel = model("驿站", "站内待取", "超时滞留", "已取件");
    private final JTable stationTable = UiTheme.table(stationModel);
    private final JLabel updated = UiTheme.hint("");

    public StatsPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        metrics.setOpaque(false);

        JPanel top = UiTheme.card(new BorderLayout(0, 12));
        JPanel right = UiTheme.row(10);
        right.add(updated);
        JButton refresh = UiTheme.ghost("刷新数据");
        refresh.addActionListener(e -> refresh());
        right.add(refresh);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(right, BorderLayout.EAST);
        top.add(head, BorderLayout.NORTH);
        top.add(metrics, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(tableCard("各驿站明细", stationTable, null), BorderLayout.CENTER);
        refresh();
    }

    @Override
    public void refresh() {
        handle(() -> {
            Stats stats = service.stats();
            metrics.removeAll();
            metrics.add(new MetricCard("站内待取", String.valueOf(stats.inStation), UiTheme.PRIMARY, "含代取中"));
            metrics.add(new MetricCard("超时滞留", String.valueOf(stats.overdue), UiTheme.DANGER, "超过 "
                    + ExpressService.OVERDUE_HOURS + " 小时"));
            metrics.add(new MetricCard("今日入库", String.valueOf(stats.todayInbound), UiTheme.SUCCESS, "按入库时间"));
            metrics.add(new MetricCard("今日出库", String.valueOf(stats.todayPicked), UiTheme.SUCCESS, "按取件时间"));
            metrics.add(new MetricCard("待接单委托", String.valueOf(stats.waitingTasks), UiTheme.WARNING, "代取大厅"));
            metrics.add(new MetricCard("进行中委托", String.valueOf(stats.activeTasks), new Color(0x6D, 0x28, 0xD9), "已接单未完成"));
            metrics.add(new MetricCard("已完成委托", String.valueOf(stats.completedTasks), UiTheme.SUCCESS, "累计"));
            metrics.add(new MetricCard("平均取件时长", stats.avgStayHours + " h", UiTheme.TEXT, "已取件包裹"));
            metrics.revalidate();
            metrics.repaint();

            stationModel.setRowCount(0);
            for (Stats.StationStat s : stats.stationStats) {
                stationModel.addRow(new Object[]{s.station, s.inStation, s.overdue, s.picked});
            }
            updated.setText("包裹 " + stats.totalParcels + " 件 · 用户 " + stats.totalUsers + " 人");
            sink.status("统计已刷新：站内 " + stats.inStation + " 件，超时 " + stats.overdue + " 件");
        });
    }

    /** 单个指标卡片。 */
    private static class MetricCard extends JPanel {
        MetricCard(String label, String value, Color accent, String hint) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            JLabel title = new JLabel(label);
            title.setFont(UiTheme.FONT_SMALL_BOLD);
            title.setForeground(UiTheme.MUTED);
            add(title, BorderLayout.NORTH);
            JLabel number = new JLabel(value);
            number.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 26));
            number.setForeground(accent);
            add(number, BorderLayout.CENTER);
            JLabel tip = new JLabel(hint);
            tip.setFont(new Font(UiTheme.FONT_NAME, Font.PLAIN, 11));
            tip.setForeground(new Color(0x94, 0xA3, 0xB8));
            add(tip, BorderLayout.SOUTH);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                    BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        }
    }
}
