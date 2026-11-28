package com.campus.express;

import com.campus.express.db.Db;
import com.campus.express.db.DbInitializer;
import com.campus.express.ui.LoginFrame;
import com.campus.express.ui.UiTheme;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import java.awt.Font;
import java.awt.GridLayout;

/** 程序入口：先确认数据库可用（自动建库建表），再打开登录页。 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        UiTheme.install();
        SwingUtilities.invokeLater(App::boot);
    }

    private static void boot() {
        while (true) {
            String error = Db.check();
            if (error == null) {
                try {
                    DbInitializer.prepare();
                } catch (RuntimeException e) {
                    error = e.getMessage();
                }
            }
            if (error == null) {
                new LoginFrame().setVisible(true);
                return;
            }
            int choice = ask(error);
            if (choice == 2) {
                System.exit(0);
                return;
            }
            if (choice == 1) {
                promptAndSavePassword();
            }
        }
    }

    /** 返回 0=重试，1=填写密码，2=退出。 */
    private static int ask(String error) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(UiTheme.FONT_NAME, Font.PLAIN, 13));
        area.setText(error + "\n\n请按顺序检查：\n"
                + "1. MySQL 服务已启动，Navicat 能正常连上 127.0.0.1:3306；\n"
                + "2. 数据库密码是否填对（点「填写数据库密码」可以直接改）；\n"
                + "3. 如果提示没有建库权限，请先在 Navicat 里运行 sql/schema.sql；\n"
                + "4. lib 目录下的 mysql-connector-j-9.1.0.jar 已加入项目依赖。\n\n"
                + "当前连接目标：" + Db.describe());
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new java.awt.Dimension(560, 300));
        Object[] options = {"重试", "填写数据库密码", "退出"};
        return JOptionPane.showOptionDialog(null, scroll, "数据库连接失败",
                JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.ERROR_MESSAGE, null, options, options[0]);
    }

    private static void promptAndSavePassword() {
        JPasswordField field = new JPasswordField(18);
        field.setFont(UiTheme.FONT);
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
        panel.add(new JLabel("MySQL 密码（就是 Navicat 连接时用的那个）："));
        panel.add(field);
        panel.add(new JLabel("账号：" + Db.describe()));
        int ok = JOptionPane.showConfirmDialog(null, panel, "填写数据库密码",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok == JOptionPane.OK_OPTION) {
            boolean saved = Db.savePassword(new String(field.getPassword()));
            if (!saved) {
                JOptionPane.showMessageDialog(null,
                        "密码已用于本次连接，但没能写回 db.properties（可能没有写权限）。",
                        "提示", JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}
