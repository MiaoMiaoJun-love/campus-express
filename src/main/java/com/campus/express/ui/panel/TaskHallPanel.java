package com.campus.express.ui.panel;

import com.campus.express.model.PickupTask;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;
import com.campus.express.util.Dates;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** 学生：代取大厅。展示所有待接单委托（包括自己发布的），别人的单可以接单赚酬金，自己的单只能查看、不能接。 */
public class TaskHallPanel extends BasePanel {
    private final DefaultTableModel model = model("委托编号", "运单号", "发布人", "计费方式", "酬金", "发布时间", "备注");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");
    private List<PickupTask> data = new ArrayList<>();

    public TaskHallPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("可接委托", table, null), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 12));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        JButton accept = UiTheme.primary("我要接单");
        accept.addActionListener(e -> acceptSelected());
        JPanel right = UiTheme.row(10);
        right.add(summary);
        right.add(refresh);
        right.add(accept);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        handle(() -> {
            data = service.hallTasks(user.getUserNo());
            model.setRowCount(0);
            for (PickupTask t : data) {
                String publisher = t.getPublisherName();
                if (t.getPublisherNo().equals(user.getUserNo())) {
                    publisher = publisher + "（我发布的）";
                }
                model.addRow(new Object[]{
                        t.getId(), t.getTrackingNo(), publisher, t.getFeeType(),
                        UiTheme.money(t.getReward()), Dates.shortOf(t.getCreateTime()), t.getNote()
                });
            }
            double total = data.stream().mapToDouble(PickupTask::getReward).sum();
            summary.setText(data.isEmpty() ? "暂无待接委托" : data.size() + " 单待接，共 " + UiTheme.money(total) + " 酬金");
            if (!data.isEmpty()) {
                sink.status("代取大厅有 " + data.size() + " 单可接，最高酬金 " + UiTheme.money(data.get(0).getReward()));
            }
        });
    }

    private void acceptSelected() {
        int row = selectedRow(table);
        if (row < 0 || row >= data.size()) {
            return;
        }
        PickupTask task = data.get(row);
        if (task.getPublisherNo().equals(user.getUserNo())) {
            warn("不能接自己发布的委托。\n这条委托是你自己发布的，可以到「我的委托」里查看或取消。");
            return;
        }
        if (!confirm("确认接下委托 " + task.getId() + "？\n运单号：" + task.getTrackingNo()
                + "\n酬金：" + UiTheme.money(task.getReward()) + "\n接单后请在 24 小时内送达。")) {
            return;
        }
        handle(() -> {
            service.acceptTask(user.getUserNo(), task.getId());
            sink.status("接单成功：" + task.getId() + "，去驿站取包裹吧");
            refresh();
            done("接单成功！\n委托编号：" + task.getId() + "\n记得带学生证到驿站取件。");
        });
    }
}
