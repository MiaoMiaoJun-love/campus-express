package com.campus.express.ui.panel;

import com.campus.express.model.Parcel;
import com.campus.express.model.ParcelStatus;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;
import com.campus.express.util.Dates;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** 驿站：取件核销。输入取件码或运单号，一键出库；顺手可以标记超时滞留。 */
public class CheckoutPanel extends BasePanel {
    private final JTextField codeField = UiTheme.field(16);
    private final DefaultTableModel model = model("取件码", "运单号", "驿站", "货架", "收件人", "状态", "停留", "入库时间");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");
    private List<Parcel> data = new ArrayList<>();

    public CheckoutPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("站内待取包裹", table, null), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 12));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel left = UiTheme.row(10);
        left.add(UiTheme.label("取件码 / 运单号", UiTheme.FONT_SMALL_BOLD, UiTheme.MUTED));
        left.add(codeField);
        JButton checkout = UiTheme.primary("核销出库");
        checkout.addActionListener(e -> checkout());
        codeField.addActionListener(e -> checkout());
        left.add(checkout);
        bar.add(left, BorderLayout.WEST);

        JPanel right = UiTheme.row(10);
        right.add(summary);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        JButton overdue = UiTheme.danger("标记超时滞留");
        overdue.addActionListener(e -> markOverdue());
        right.add(refresh);
        right.add(overdue);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        handle(() -> {
            List<Parcel> all = service.parcels().findAll();
            data = new ArrayList<>();
            for (Parcel p : all) {
                ParcelStatus s = p.getStatus();
                if (s == ParcelStatus.IN_STATION || s == ParcelStatus.OVERDUE || s == ParcelStatus.PROXY_ASSIGNED) {
                    data.add(p);
                }
            }
            model.setRowCount(0);
            for (Parcel p : data) {
                model.addRow(new Object[]{
                        p.getPickupCode(), p.getTrackingNo(), p.getStation(), p.getShelfNo(),
                        p.getReceiverName(), p.getStatus().label(), p.stayHours() + " 小时",
                        Dates.shortOf(p.getInboundTime())
                });
            }
            long overdue = data.stream().filter(p -> p.getStatus() == ParcelStatus.OVERDUE).count();
            summary.setText("站内 " + data.size() + " 件，超时 " + overdue + " 件");
            if (overdue > 0) {
                sink.status("有 " + overdue + " 个包裹超时滞留，建议联系收件人");
            }
        });
    }

    private void checkout() {
        String key = codeField.getText();
        handle(() -> {
            Parcel p = service.checkout(key, user.getUserNo());
            done("核销成功！\n运单号：" + p.getTrackingNo() + "\n收件人：" + p.getReceiverName()
                    + "\n包裹已出库，状态：已取件");
            codeField.setText("");
            sink.status("核销成功：" + p.getTrackingNo());
            refresh();
        });
    }

    private void markOverdue() {
        handle(() -> {
            int n = service.markOverdue(user.getUserNo());
            done(n > 0 ? "已标记 " + n + " 个超时滞留包裹（超过 " + ExpressService.OVERDUE_HOURS + " 小时未取）"
                    : "当前没有新的超时包裹（阈值：" + ExpressService.OVERDUE_HOURS + " 小时）");
            refresh();
        });
    }
}
