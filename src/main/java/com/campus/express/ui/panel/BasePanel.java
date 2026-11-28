package com.campus.express.ui.panel;

import com.campus.express.exception.BusinessException;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.Refreshable;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;

/** 所有功能面板的基类：统一边距、异常提示、表格卡片。 */
public abstract class BasePanel extends JPanel implements Refreshable {
    protected final User user;
    protected final ExpressService service;
    protected final StatusSink sink;

    protected BasePanel(User user, ExpressService service, StatusSink sink) {
        this.user = user;
        this.service = service;
        this.sink = sink;
        setOpaque(false);
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 22, 14, 22));
    }

    /** 包装用户操作：业务异常弹提示，不把堆栈甩给用户。 */
    protected void handle(Runnable action) {
        try {
            action.run();
        } catch (BusinessException e) {
            warn(e.getMessage());
        } catch (RuntimeException e) {
            warn("操作失败：" + e.getMessage());
        }
    }

    protected void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "提示", JOptionPane.WARNING_MESSAGE);
    }

    protected void done(String message) {
        JOptionPane.showMessageDialog(this, message, "完成", JOptionPane.INFORMATION_MESSAGE);
    }

    protected boolean confirm(String message) {
        return JOptionPane.showConfirmDialog(this, message, "确认", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** 表格卡片：白底圆角 + 标题行。 */
    protected JPanel tableCard(String title, JTable table, JPanel actions) {
        JPanel card = UiTheme.card(new BorderLayout(0, 10));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UiTheme.title(title), BorderLayout.WEST);
        if (actions != null) {
            head.add(actions, BorderLayout.EAST);
        }
        card.add(head, BorderLayout.NORTH);
        JScrollPane sp = UiTheme.scroll(table);
        card.add(sp, BorderLayout.CENTER);
        return card;
    }

    protected DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    protected int selectedRow(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) {
            warn("请先在表格里选中一行");
            return -1;
        }
        return table.convertRowIndexToModel(row);
    }
}
