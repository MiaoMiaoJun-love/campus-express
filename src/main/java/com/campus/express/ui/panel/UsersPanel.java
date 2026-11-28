package com.campus.express.ui.panel;

import com.campus.express.model.Student;
import com.campus.express.model.User;
import com.campus.express.service.AuthService;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.StatusSink;
import com.campus.express.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/** 管理员：用户管理。学生账号由管理员统一建，初始密码 123456。 */
public class UsersPanel extends BasePanel {
    private final AuthService auth = new AuthService();
    private final DefaultTableModel model = model("账号", "姓名", "角色", "班级 / 驿站 / 职务", "信誉分", "等级");
    private final JTable table = UiTheme.table(model);
    private final JLabel summary = UiTheme.hint("");
    private List<User> data = new ArrayList<>();

    public UsersPanel(User user, ExpressService service, StatusSink sink) {
        super(user, service, sink);
        add(buildTop(), BorderLayout.NORTH);
        add(tableCard("全部账号", table, null), BorderLayout.CENTER);
        refresh();
    }

    private JPanel buildTop() {
        JPanel card = UiTheme.card(new BorderLayout(0, 12));
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> refresh());
        JButton reset = UiTheme.ghost("重置密码");
        reset.addActionListener(e -> resetPassword());
        JButton add = UiTheme.primary("新增学生账号");
        add.addActionListener(e -> addStudent());
        JPanel right = UiTheme.row(10);
        right.add(summary);
        right.add(refresh);
        right.add(reset);
        right.add(add);
        bar.add(right, BorderLayout.EAST);
        card.add(bar, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void refresh() {
        handle(() -> {
            data = service.users().findAll();
            model.setRowCount(0);
            for (User u : data) {
                model.addRow(new Object[]{
                        u.getUserNo(), u.getName(), u.roleLabel(), u.getOrgValue(), u.getCredit(), u.creditLevel()
                });
            }
            long students = data.stream().filter(u -> u instanceof Student).count();
            summary.setText("共 " + data.size() + " 个账号，其中学生 " + students + " 人");
        });
    }

    private void addStudent() {
        JTextField no = UiTheme.field(12);
        JTextField name = UiTheme.field(12);
        JTextField clazz = UiTheme.field(12);
        JTextField password = UiTheme.field(12);
        password.setText("123456");
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        form.add(new JLabel("学号"));
        form.add(no);
        form.add(new JLabel("姓名"));
        form.add(name);
        form.add(new JLabel("班级"));
        form.add(clazz);
        form.add(new JLabel("初始密码"));
        form.add(password);
        if (JOptionPane.showConfirmDialog(this, form, "新增学生账号", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        handle(() -> {
            Student s = auth.createStudent(no.getText(), name.getText(), clazz.getText(), password.getText());
            done("账号已创建：" + s.getUserNo() + " / " + s.getName() + "\n初始密码：" + password.getText());
            refresh();
        });
    }

    private void resetPassword() {
        int row = selectedRow(table);
        if (row < 0 || row >= data.size()) {
            return;
        }
        User u = data.get(row);
        String pwd = JOptionPane.showInputDialog(this, "给 " + u.getName() + "（" + u.getUserNo() + "）设置新密码：",
                "重置密码", JOptionPane.PLAIN_MESSAGE);
        if (pwd == null || pwd.isBlank()) {
            return;
        }
        handle(() -> {
            auth.resetPassword(u.getUserNo(), pwd.trim());
            done("密码已重置，新密码：" + pwd.trim());
        });
    }
}
