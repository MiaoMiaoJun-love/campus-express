package com.campus.express.ui.panel;

import com.campus.express.model.PickupTask;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;
import com.campus.express.util.Dates;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** 学生：我的委托（我发布的 / 我接的单）。 */
public class MyTasksPanel extends BasePanel {
    private final DefaultTableModel pubModel = model("委托编号", "运单号", "接单人", "计费方式", "酬金", "状态", "发布时间", "备注");
    private final JTable pubTable = UiTheme.table(pubModel);
    private final DefaultTableModel takeModel = model("委托编号", "运单号", "发布人", "酬金", "状态", "接单时间", "备注");
    private final JTable takeTable = UiTheme.table(takeModel);
    private final JLabel summary = UiTheme.hint("");
    private List<PickupTask> published = new ArrayList<>();
    private List<PickupTask> accepted = new ArrayList<>();

    public MyTasksPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 8));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        JPanel right = UiTheme.row(10);
        right.add(summary);
        right.add(refresh);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTabs() {
        java.awt.CardLayout cards = new java.awt.CardLayout();
        JPanel body = new JPanel(cards);
        body.setOpaque(false);
        body.add(wrap(pubTable, publishedActions()), "pub");
        body.add(wrap(takeTable, acceptedActions()), "take");

        UiTheme.Segmented segmented = new UiTheme.Segmented(
                new String[]{"我发布的委托", "我接的委托"},
                index -> cards.show(body, index == 0 ? "pub" : "take"));

        JPanel holder = UiTheme.card(new BorderLayout(0, 10));
        holder.add(segmented, BorderLayout.NORTH);
        holder.add(body, BorderLayout.CENTER);
        return holder;
    }

    private JPanel wrap(JTable table, JPanel actions) {
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(UiTheme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 2, 2, 2));
        panel.add(actions, BorderLayout.NORTH);
        panel.add(UiTheme.scroll(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel publishedActions() {
        JPanel bar = UiTheme.row(10);
        JButton cancel = UiTheme.danger("取消委托");
        cancel.addActionListener(e -> cancelPublished());
        bar.add(cancel);
        return bar;
    }

    private JPanel acceptedActions() {
        JPanel bar = UiTheme.row(10);
        JButton finish = UiTheme.primary("确认送达");
        finish.addActionListener(e -> completeAccepted());
        JButton cancel = UiTheme.ghost("放弃接单");
        cancel.addActionListener(e -> cancelAccepted());
        bar.add(finish);
        bar.add(cancel);
        return bar;
    }

    @Override
    public void refresh() {
        handle(() -> {
            published = service.myPublishedTasks(user.getUserNo());
            accepted = service.myAcceptedTasks(user.getUserNo());
            pubModel.setRowCount(0);
            for (PickupTask t : published) {
                pubModel.addRow(new Object[]{
                        t.getId(), t.getTrackingNo(), t.getTakerName() == null ? "—" : t.getTakerName(),
                        t.getFeeType(), UiTheme.money(t.getReward()), t.getStatus().label(),
                        Dates.shortOf(t.getCreateTime()), t.getNote()
                });
            }
            takeModel.setRowCount(0);
            for (PickupTask t : accepted) {
                takeModel.addRow(new Object[]{
                        t.getId(), t.getTrackingNo(), t.getPublisherName(),
                        UiTheme.money(t.getReward()), t.getStatus().label(),
                        Dates.shortOf(t.getAcceptTime()), t.getNote()
                });
            }
            long running = accepted.stream().filter(t -> t.getStatus().isActive()).count();
            summary.setText("发布 " + published.size() + " 单，接了 " + accepted.size() + " 单，进行中 " + running + " 单");
        });
    }

    private void cancelPublished() {
        int row = selectedRow(pubTable);
        if (row < 0 || row >= published.size()) {
            return;
        }
        PickupTask task = published.get(row);
        if (!task.getStatus().isActive()) {
            warn("该委托当前状态为「" + task.getStatus().label() + "」，不需要取消");
            return;
        }
        if (!confirm("取消委托 " + task.getId() + "？\n取消会扣 3 分信誉分。")) {
            return;
        }
        handle(() -> {
            service.cancelTask(user.getUserNo(), task.getId(), "发布人主动取消");
            refresh();
            sink.status("已取消委托 " + task.getId());
        });
    }

    private void cancelAccepted() {
        int row = selectedRow(takeTable);
        if (row < 0 || row >= accepted.size()) {
            return;
        }
        PickupTask task = accepted.get(row);
        if (task.getStatus() != com.campus.express.model.TaskStatus.ACCEPTED) {
            warn("只有「已接单」的委托才能放弃");
            return;
        }
        if (!confirm("放弃接单 " + task.getId() + "？\n放弃会扣 3 分信誉分。")) {
            return;
        }
        handle(() -> {
            service.cancelTask(user.getUserNo(), task.getId(), "接单人放弃");
            refresh();
            sink.status("已放弃委托 " + task.getId());
        });
    }

    private void completeAccepted() {
        int row = selectedRow(takeTable);
        if (row < 0 || row >= accepted.size()) {
            return;
        }
        PickupTask task = accepted.get(row);
        if (!confirm("确认已把包裹送到并交付给 " + task.getPublisherName() + "？")) {
            return;
        }
        handle(() -> {
            service.completeTask(user.getUserNo(), task.getId());
            refresh();
            sink.status("委托 " + task.getId() + " 已完成，信誉分 +2");
            done("完成！本次酬金 " + UiTheme.money(task.getReward()) + "，信誉分 +2。");
        });
    }
}
