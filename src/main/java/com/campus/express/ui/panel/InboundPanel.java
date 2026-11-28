package com.campus.express.ui.panel;

import com.campus.express.model.Parcel;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;
import com.campus.express.util.Dates;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.ArrayList;
import java.util.List;

/** 驿站：入库登记。填运单号和收件人，系统生成 6 位取件码。 */
public class InboundPanel extends BasePanel {
    private final JTextField trackingField = UiTheme.field(14);
    private final JComboBox<String> stationBox = UiTheme.combo(
            new String[]{"南苑菜鸟驿站", "北苑京东驿站", "西苑邮政驿站"});
    private final JTextField shelfField = UiTheme.field(8);
    private final JTextField receiverField = UiTheme.field(10);
    private final JTextField weightField = UiTheme.field(6);
    private final JTextField remarkField = UiTheme.field(18);
    private final JLabel receiverHint = UiTheme.hint(" ");
    private final DefaultTableModel model = model("包裹编号", "运单号", "驿站", "货架", "收件人", "取件码", "状态", "入库时间");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");
    private List<Parcel> data = new ArrayList<>();

    public InboundPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        stationBox.setEditable(true);
        if (user.getOrgValue() != null && !user.getOrgValue().isBlank()) {
            stationBox.setSelectedItem(user.getOrgValue());
        }
        add(buildForm(), BorderLayout.NORTH);
        add(tableCard("最近入库", table, null), BorderLayout.CENTER);
        receiverField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                String name = service.users().findNameByNo(receiverField.getText().trim());
                receiverHint.setText(name == null ? "未找到该学号" : "收件人：" + name);
                receiverHint.setForeground(name == null ? UiTheme.WARNING : UiTheme.SUCCESS);
            }
        });
        refresh();
    }

    private JPanel buildForm() {
        JPanel card = UiTheme.card(new BorderLayout(0, 14));
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(4, 0, 4, 16);

        gc.gridx = 0;
        gc.gridy = 0;
        form.add(label("运单号 *"), gc);
        gc.gridx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(trackingField, gc);

        gc.gridx = 2;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("驿站 *"), gc);
        gc.gridx = 3;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(stationBox, gc);

        gc.gridx = 0;
        gc.gridy = 1;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("货架位"), gc);
        gc.gridx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(shelfField, gc);

        gc.gridx = 2;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("重量(kg) *"), gc);
        gc.gridx = 3;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(weightField, gc);

        gc.gridx = 0;
        gc.gridy = 2;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("收件人学号 *"), gc);
        gc.gridx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(receiverField, gc);
        gc.gridx = 2;
        gc.gridwidth = 2;
        form.add(receiverHint, gc);
        gc.gridwidth = 1;

        gc.gridx = 0;
        gc.gridy = 3;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("备注"), gc);
        gc.gridx = 1;
        gc.gridwidth = 3;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(remarkField, gc);
        gc.gridwidth = 1;
        card.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JButton submit = UiTheme.primary("确认入库");
        submit.addActionListener(e -> submit());
        JPanel right = UiTheme.row(10);
        right.add(summary);
        JButton refresh = UiTheme.ghost("刷新列表");
        refresh.addActionListener(e -> refresh());
        right.add(refresh);
        right.add(submit);
        footer.add(right, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JLabel label(String text) {
        return UiTheme.label(text, UiTheme.FONT_SMALL_BOLD, UiTheme.MUTED);
    }

    @Override
    public void refresh() {
        handle(() -> {
            data = service.parcels().findAll();
            model.setRowCount(0);
            int limit = Math.min(data.size(), 60);
            for (int i = 0; i < limit; i++) {
                Parcel p = data.get(i);
                model.addRow(new Object[]{
                        p.getId(), p.getTrackingNo(), p.getStation(), p.getShelfNo(),
                        p.getReceiverName() + "（" + p.getReceiverNo() + "）", p.getPickupCode(),
                        p.getStatus().label(), Dates.shortOf(p.getInboundTime())
                });
            }
            summary.setText("共 " + data.size() + " 个包裹，最近 " + limit + " 条");
        });
    }

    private void submit() {
        String tracking = trackingField.getText();
        String station = (String) stationBox.getSelectedItem();
        String shelf = shelfField.getText();
        String receiver = receiverField.getText();
        String remark = remarkField.getText();
        double weight;
        try {
            weight = Double.parseDouble(weightField.getText().trim());
        } catch (NumberFormatException e) {
            warn("重量请填写数字，例如 1.5");
            return;
        }
        handle(() -> {
            Parcel p = service.inbound(tracking, station, shelf, receiver, weight, remark, user.getUserNo());
            done("入库成功！\n运单号：" + p.getTrackingNo() + "\n收件人：" + p.getReceiverName()
                    + "\n取件码：" + p.getPickupCode() + "\n请把取件码告知收件人。");
            trackingField.setText("");
            shelfField.setText("");
            receiverField.setText("");
            weightField.setText("");
            remarkField.setText("");
            receiverHint.setText(" ");
            sink.status("入库成功：" + p.getTrackingNo() + "，取件码 " + p.getPickupCode());
            refresh();
        });
    }
}
