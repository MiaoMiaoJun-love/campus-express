package com.campus.express.ui;

import com.campus.express.db.Db;
import com.campus.express.model.Role;
import com.campus.express.model.User;
import com.campus.express.service.AuthService;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.panel.CheckoutPanel;
import com.campus.express.ui.panel.InboundPanel;
import com.campus.express.ui.panel.LogsPanel;
import com.campus.express.ui.panel.MyParcelsPanel;
import com.campus.express.ui.panel.MyTasksPanel;
import com.campus.express.ui.panel.QueryPanel;
import com.campus.express.ui.panel.StatsPanel;
import com.campus.express.ui.panel.TaskHallPanel;
import com.campus.express.ui.panel.UsersPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** 主界面：左侧导航 + 顶部标题栏 + 内容区 + 底部状态栏，按角色装配不同功能。 */
public class MainFrame extends JFrame implements StatusSink {
    private final User user;
    private final ExpressService service;
    private final AuthService auth;

    private final JPanel content = new JPanel(new CardLayout());
    private JPanel navBox;
    private final JLabel pageTitle = UiTheme.label("", UiTheme.FONT_H2, UiTheme.TEXT);
    private final JLabel pageSub = UiTheme.hint("");
    private final JLabel statusLabel = UiTheme.hint("");
    private final List<NavButton> navButtons = new ArrayList<>();
    private final Timer statusTimer;
    private Refreshable current;
    private String currentName;

    public MainFrame(User user, ExpressService service, AuthService auth) {
        this.user = user;
        this.service = service;
        this.auth = auth;

        setTitle("校园快递驿站代取系统 · " + user.roleLabel() + "端 · " + user.getName());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setMinimumSize(new Dimension(1120, 700));
        setLocationRelativeTo(null);
        setContentPane(buildRoot());
        statusTimer = new Timer(8000, e -> resetStatus());
        statusTimer.setRepeats(false);
        service.addListener(this::onServiceEvent);
        status("欢迎回来，" + user.getName() + "（" + user.roleLabel() + "）");
        if (user.role() == Role.WORKER) {
            try {
                service.markOverdue(user.getUserNo());
            } catch (RuntimeException ignored) {
                // 统计失败不影响登录
            }
        }
    }

    private JPanel buildRoot() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(buildHeader(), BorderLayout.NORTH);

        content.setOpaque(false);
        buildNavItems();
        main.add(content, BorderLayout.CENTER);
        main.add(buildStatusBar(), BorderLayout.SOUTH);
        root.add(main, BorderLayout.CENTER);
        return root;
    }

    // ------------------------------------------------------------ 侧边栏

    private JPanel buildSidebar() {
        JPanel side = new JPanel();
        side.setPreferredSize(new Dimension(232, 0));
        side.setBackground(new Color(0xFF, 0xFF, 0xFF));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UiTheme.BORDER));

        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createEmptyBorder(22, 20, 18, 16));
        JLabel logo = new JLabel("驿", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiTheme.PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setOpaque(false);
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 20));
        logo.setPreferredSize(new Dimension(40, 40));
        brand.add(logo, BorderLayout.WEST);

        JPanel names = new JPanel();
        names.setOpaque(false);
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        JLabel t1 = UiTheme.label("快递驿站", UiTheme.FONT_BOLD, UiTheme.TEXT);
        JLabel t2 = UiTheme.label("代取系统 v1.0", UiTheme.FONT_SMALL, UiTheme.MUTED);
        t1.setAlignmentX(Component.LEFT_ALIGNMENT);
        t2.setAlignmentX(Component.LEFT_ALIGNMENT);
        names.add(t1);
        names.add(Box.createVerticalStrut(2));
        names.add(t2);
        brand.add(names, BorderLayout.CENTER);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        side.add(brand);

        JPanel navBox = new JPanel();
        navBox.setOpaque(false);
        navBox.setLayout(new BoxLayout(navBox, BoxLayout.Y_AXIS));
        navBox.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        this.navBox = navBox;
        side.add(navBox);

        side.add(Box.createVerticalGlue());
        side.add(buildUserCard());
        return side;
    }

    private JPanel buildUserCard() {
        JPanel card = new JPanel();
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(12, 18, 18, 18));
        JSeparator line = new JSeparator();
        line.setForeground(UiTheme.BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        card.add(line);
        card.add(Box.createVerticalStrut(12));

        JLabel name = UiTheme.label(user.getName(), UiTheme.FONT_BOLD, UiTheme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(name);
        card.add(Box.createVerticalStrut(2));
        JLabel role = UiTheme.label(user.roleLabel() + " · " + user.getUserNo(), UiTheme.FONT_SMALL, UiTheme.MUTED);
        role.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(role);
        card.add(Box.createVerticalStrut(6));
        JLabel credit = UiTheme.label("信誉分 " + user.getCredit() + "（" + user.creditLevel() + "）",
                UiTheme.FONT_SMALL, UiTheme.SUCCESS);
        credit.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(credit);
        if (user.getOrgValue() != null && !user.getOrgValue().isBlank()
                && user.role() != Role.ADMIN) {
            JLabel org = UiTheme.label(user.getOrgValue(), UiTheme.FONT_SMALL, UiTheme.MUTED);
            org.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(org);
        }
        card.add(Box.createVerticalStrut(12));
        JButton logout = UiTheme.ghost("退出登录");
        logout.setAlignmentX(Component.LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        card.add(logout);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));
        return card;
    }

    // ------------------------------------------------------------ 导航

    private record NavItem(String title, String subtitle, java.util.function.Supplier<JPanel> factory) {
    }

    private List<NavItem> navItems() {
        List<NavItem> items = new ArrayList<>();
        if (user.role() == Role.STUDENT) {
            items.add(new NavItem("我的包裹", "查看取件码、发布代取",
                    () -> new MyParcelsPanel(user, service, this)));
            items.add(new NavItem("代取大厅", "接单赚酬金",
                    () -> new TaskHallPanel(user, service, this)));
            items.add(new NavItem("我的委托", "我发布的 / 我接的单",
                    () -> new MyTasksPanel(user, service, this)));
        } else if (user.role() == Role.WORKER) {
            items.add(new NavItem("入库登记", "登记包裹、生成取件码",
                    () -> new InboundPanel(user, service, this)));
            items.add(new NavItem("取件核销", "输入取件码出库",
                    () -> new CheckoutPanel(user, service, this)));
            items.add(new NavItem("包裹查询", "按运单号 / 学号 / 取件码查",
                    () -> new QueryPanel(user, service, this)));
            items.add(new NavItem("数据统计", "站内滞留、出入库与代取统计",
                    () -> new StatsPanel(user, service, this)));
        } else {
            items.add(new NavItem("数据统计", "全局运行情况",
                    () -> new StatsPanel(user, service, this)));
            items.add(new NavItem("包裹查询", "全站包裹检索",
                    () -> new QueryPanel(user, service, this)));
            items.add(new NavItem("用户管理", "学生 / 驿站 / 管理员账号",
                    () -> new UsersPanel(user, service, this)));
            items.add(new NavItem("操作日志", "关键动作留痕",
                    () -> new LogsPanel(user, service, this)));
        }
        return items;
    }

    private void buildNavItems() {
        navBox.removeAll();
        navButtons.clear();
        List<NavItem> items = navItems();
        for (NavItem item : items) {
            JPanel panel = item.factory().get();
            content.add(panel, item.title());
            NavButton button = new NavButton(item.title());
            button.addActionListener(e -> select(item.title()));
            navButtons.add(button);
            navBox.add(button);
            navBox.add(Box.createVerticalStrut(4));
        }
        if (!items.isEmpty()) {
            select(items.get(0).title());
        }
    }

    /** 供截图工具 / 自动化测试切换页面。 */
    public void selectNav(String title) {
        select(title);
    }

    private void select(String name) {        ((CardLayout) content.getLayout()).show(content, name);
        List<NavItem> items = navItems();
        for (int i = 0; i < navButtons.size(); i++) {
            boolean active = items.get(i).title().equals(name);
            navButtons.get(i).setSelected(active);
        }
        for (NavItem item : items) {
            if (item.title().equals(name)) {
                pageTitle.setText(item.title());
                pageSub.setText(item.subtitle());
                break;
            }
        }
        currentName = name;
        for (Component c : content.getComponents()) {
            if (c.isVisible() && c instanceof Refreshable r) {
                current = r;
                r.refresh();
                break;
            }
        }
    }

    // ------------------------------------------------------------ 顶栏 / 状态栏

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(14, 24, 14, 24)));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSub.setAlignmentX(Component.LEFT_ALIGNMENT);
        titles.add(pageTitle);
        titles.add(Box.createVerticalStrut(3));
        titles.add(pageSub);
        header.add(titles, BorderLayout.WEST);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        JLabel date = UiTheme.hint(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy 年 M 月 d 日")));
        right.add(date);
        right.add(Box.createHorizontalStrut(14));
        JButton refresh = UiTheme.ghost("刷新");
        refresh.addActionListener(e -> {
            if (current != null) {
                current.refresh();
                status("已刷新");
            }
        });
        right.add(refresh);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 24, 6, 24)));
        bar.add(statusLabel, BorderLayout.WEST);
        JLabel db = UiTheme.hint("MySQL · " + Db.describe());
        bar.add(db, BorderLayout.EAST);
        return bar;
    }

    @Override
    public void status(String message) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.setForeground(UiTheme.MUTED);
        if (statusTimer != null) {
            statusTimer.restart();
        }
    }

    private void resetStatus() {
        statusLabel.setText("就绪 · 当前登录：" + user.getName() + "（" + user.roleLabel() + "）");
    }

    private void onServiceEvent(String message) {
        status(message);
        if (current != null) {
            current.refresh();
        }
    }

    /** 导航按钮：选中态浅蓝底 + 主色文字。 */
    private static class NavButton extends JButton {
        private boolean selected;
        private boolean hover;

        NavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(UiTheme.FONT_BOLD);
            setForeground(UiTheme.MUTED);
            setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        @Override
        public void setSelected(boolean value) {
            this.selected = value;
            setForeground(value ? UiTheme.PRIMARY : UiTheme.MUTED);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g2.setColor(UiTheme.PRIMARY_SOFT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            } else if (hover) {
                g2.setColor(new Color(0xF1, 0xF5, 0xF9));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
