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
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;

/** 驿站 / 管理员：包裹综合查询，支持关键字与状态组合。 */
public class QueryPanel extends BasePanel {
    private final JTextField keywordField = UiTheme.field(16);
    private final JComboBox<String> statusBox;
    private final DefaultTableModel model = model("包裹编号", "运单号", "驿站", "货架", "收件人", "学号",
            "取件码", "状态", "入库时间", "取件时间", "备注");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");
    private List<Parcel> data = new ArrayList<>();

    public QueryPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        String[] options = new String[ParcelStatus.values().length + 1];
        options[0] = "全部状态";
        for (int i = 0; i < ParcelStatus.values().length; i++) {
            options[i + 1] = ParcelStatus.values()[i].label();
        }
        statusBox = UiTheme.combo(options);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("查询结果", table, null), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 12));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel left = UiTheme.row(10);
        left.add(UiTheme.label("关键字", UiTheme.FONT_SMALL_BOLD, UiTheme.MUTED));
        left.add(keywordField);
        left.add(statusBox);
        JButton search = UiTheme.primary("查询");
        search.addActionListener(e -> doSearch());
        keywordField.addActionListener(e -> doSearch());
        JButton reset = UiTheme.ghost("重置");
        reset.addActionListener(e -> {
            keywordField.setText("");
            statusBox.setSelectedIndex(0);
            doSearch();
        });
        left.add(search);
        left.add(reset);
        bar.add(left, BorderLayout.WEST);

        JPanel right = UiTheme.row(10);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        right.add(summary);
        right.add(refresh);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        doSearch();
    }

    private void doSearch() {
        handle(() -> {
            ParcelStatus status = null;
            int index = statusBox.getSelectedIndex();
            if (index > 0) {
                status = ParcelStatus.values()[index - 1];
            }
            data = service.parcels().search(keywordField.getText(), status);
            model.setRowCount(0);
            for (Parcel p : data) {
                model.addRow(new Object[]{
                        p.getId(), p.getTrackingNo(), p.getStation(), p.getShelfNo(), p.getReceiverName(),
                        p.getReceiverNo(), p.getPickupCode(), p.getStatus().label(),
                        Dates.shortOf(p.getInboundTime()), Dates.shortOf(p.getPickedTime()), p.getRemark()
                });
            }
            summary.setText("共 " + data.size() + " 条结果");
        });
    }
}
