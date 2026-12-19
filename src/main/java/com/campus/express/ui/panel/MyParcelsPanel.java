package com.campus.express.ui.panel;

import com.campus.express.model.Parcel;
import com.campus.express.model.ParcelStatus;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;
import com.campus.express.util.Dates;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/** 学生：我的包裹。列表里直接看到取件码，选中可一键发布代取。 */
public class MyParcelsPanel extends BasePanel {
    private final DefaultTableModel model = model("包裹编号", "运单号", "驿站", "货架", "取件码", "重量", "状态", "入库时间", "备注");
    private final JTable table = UiTheme.table(model);
    private final JComboBox<String> statusFilter = UiTheme.combo(
            new String[]{"全部状态", "站内待取", "代取中", "超时滞留", "已取件"});
    private final JLabel summary = UiTheme.hint("");
    private List<Parcel> data = new ArrayList<>();

    public MyParcelsPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("包裹列表", table, null), BorderLayout.CENTER);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    publishSelected();
                }
            }
        });
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 12));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel left = UiTheme.row(10);
        left.add(UiTheme.hint("状态筛选"));
        statusFilter.addActionListener(e -> fillTable());
        left.add(statusFilter);
        bar.add(left, BorderLayout.WEST);

        JPanel right = UiTheme.row(10);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        JButton publish = UiTheme.primary("发布代取");
        publish.addActionListener(e -> publishSelected());
        right.add(summary);
        right.add(refresh);
        right.add(publish);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }
    @Override
    public void refresh() {
        handle(() -> {
            data = service.myParcels(user.getUserNo());
            fillTable();
            long waiting = data.stream().filter(p -> p.getStatus().isWaiting()).count();
            summary.setText("共 " + data.size() + " 个包裹，其中待取 " + waiting + " 个");
            if (waiting > 0) {
                sink.status("你有 " + waiting + " 个包裹还在驿站，记得及时取件");
            }
        });
    }

    private void fillTable() {
        String filter = (String) statusFilter.getSelectedItem();
        model.setRowCount(0);
        for (Parcel p : data) {
            if (!matches(p, filter)) {
                continue;
            }
            model.addRow(new Object[]{
                    p.getId(), p.getTrackingNo(), p.getStation(), p.getShelfNo(), p.getPickupCode(),
                    p.getWeight() + " kg", p.getStatus().label(), Dates.shortOf(p.getInboundTime()), p.getRemark()
            });
        }
    }

    private boolean matches(Parcel p, String filter) {
        if (filter == null || "全部状态".equals(filter)) {
            return true;
        }
        ParcelStatus expected = switch (filter) {
            case "站内待取" -> ParcelStatus.IN_STATION;
            case "代取中" -> ParcelStatus.PROXY_ASSIGNED;
            case "超时滞留" -> ParcelStatus.OVERDUE;
            case "已取件" -> ParcelStatus.PICKED;
            default -> null;
        };
        return expected == null || p.getStatus() == expected;
    }

    private void publishSelected() {
        int row = selectedRow(table);
        if (row < 0 || row >= model.getRowCount()) {
            return;
        }
        String parcelId = (String) model.getValueAt(row, 0);
        Parcel parcel = data.stream().filter(p -> p.getId().equals(parcelId)).findFirst().orElse(null);
        if (parcel == null) {
            return;
        }
        if (!parcel.getStatus().isWaiting()) {
            warn("包裹当前状态为「" + parcel.getStatus().label() + "」，不能发布代取");
            return;
        }
        var active = service.tasks().findActiveByParcel(parcel.getId());
        if (active.isPresent()) {
            warn("包裹 " + parcel.getTrackingNo() + " 已经发布过代取委托：\n"
                    + active.get().getId() + "（" + active.get().getStatus().label() + "，酬金 "
                    + UiTheme.money(active.get().getReward()) + "）\n\n"
                    + "可以到「我的委托 → 我发布的委托」查看进度；\n"
                    + "如果想重新发布，先在那里取消原来的委托。");
            return;
        }
        PublishTaskDialog.open(this, service, user, parcel);
        refresh();
    }
}
