package com.campus.express.ui.panel;

import com.campus.express.model.OpLog;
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
import java.util.List;

/** 管理员：操作日志，任何入库/核销/代取动作都能追溯。 */
public class LogsPanel extends BasePanel {
    private final DefaultTableModel model = model("时间", "操作人", "动作", "详情");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");

    public LogsPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("最近 200 条日志", table, null), BorderLayout.CENTER);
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

    @Override
    public void refresh() {
        handle(() -> {
            List<OpLog> logs = service.logs().recent(200);
            model.setRowCount(0);
            for (OpLog log : logs) {
                model.addRow(new Object[]{
                        Dates.fullOf(log.getOpTime()), log.getActor(), log.getAction(), log.getDetail()
                });
            }
            summary.setText("显示最近 " + logs.size() + " 条");
        });
    }
}
