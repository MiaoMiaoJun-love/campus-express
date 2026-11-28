package com.campus.express.ui;

import com.campus.express.db.Db;
import com.campus.express.exception.BusinessException;
import com.campus.express.model.User;
import com.campus.express.service.AuthService;
import com.campus.express.service.ExpressService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/** 登录页：左边品牌区，右边表单，输错密码只提示不弹窗。 */
public class LoginFrame extends JFrame {
    private final AuthService auth = new AuthService();
    private final ExpressService service = new ExpressService();

    private final JTextField accountField = UiTheme.field(18);
    private final JPasswordField passwordField = new JPasswordField(18);
    private final JLabel errorLabel = UiTheme.label(" ", UiTheme.FONT_SMALL, UiTheme.DANGER);
    private final JButton loginButton = UiTheme.primary("登 录");

    public LoginFrame() {
        setTitle("校园快递驿站 · 代取系统");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(920, 580);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        getRootPane().setDefaultButton(loginButton);
        accountField.setText("2025950244");
        passwordField.setText("123456");
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UiTheme.BG);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1;
        gc.weighty = 1;
        gc.fill = GridBagConstraints.BOTH;
        gc.insets = new Insets(28, 28, 28, 28);
        gc.ipady = 0;

        JPanel shell = new UiTheme.RoundedPanel(Color.WHITE, 20, UiTheme.BORDER);
        shell.setLayout(new BorderLayout());
        shell.add(buildBrand(), BorderLayout.WEST);
        shell.add(buildForm(), BorderLayout.CENTER);
        root.add(shell, gc);
        return root;
    }

    private JPanel buildBrand() {
        JPanel brand = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x1E, 0x40, 0xC8), getWidth(), getHeight(),
                        new Color(0x38, 0x8B, 0xFD)));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(new Color(255, 255, 255, 26));
                g2.fillOval(getWidth() - 130, -60, 220, 220);
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(-70, getHeight() - 130, 200, 200);
                g2.dispose();
            }
        };
        brand.setOpaque(false);
        brand.setPreferredSize(new Dimension(380, 0));
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(BorderFactory.createEmptyBorder(56, 40, 40, 32));

        JLabel tag = new JLabel("CAMPUS EXPRESS");
        tag.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 12));
        tag.setForeground(new Color(255, 255, 255, 160));
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(tag);
        brand.add(Box.createVerticalStrut(14));

        JLabel big = new JLabel("校园快递驿站");
        big.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 30));
        big.setForeground(Color.WHITE);
        big.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(big);
        brand.add(Box.createVerticalStrut(2));

        JLabel big2 = new JLabel("代取系统");
        big2.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 30));
        big2.setForeground(Color.WHITE);
        big2.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(big2);
        brand.add(Box.createVerticalStrut(18));

        JLabel desc = new JLabel("<html>驿站入库生成取件码，学生发布代取委托，<br>同学接单跑腿，全程状态可查。</html>");
        desc.setFont(new Font(UiTheme.FONT_NAME, Font.PLAIN, 13));
        desc.setForeground(new Color(255, 255, 255, 200));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(desc);
        brand.add(Box.createVerticalStrut(30));

        for (String line : new String[]{"•  包裹入库 · 取件码自动生成", "•  代取委托 · 抢单与酬金结算", "•  出库核销 · 超时滞留预警"}) {
            JLabel item = new JLabel(line);
            item.setFont(new Font(UiTheme.FONT_NAME, Font.PLAIN, 13));
            item.setForeground(new Color(255, 255, 255, 225));
            item.setAlignmentX(Component.LEFT_ALIGNMENT);
            item.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
            brand.add(item);
        }
        brand.add(Box.createVerticalGlue());

        JPanel dbCard = new JPanel(new BorderLayout());
        dbCard.setOpaque(false);
        JLabel dbTitle = new JLabel("数据库");
        dbTitle.setFont(UiTheme.FONT_SMALL_BOLD);
        dbTitle.setForeground(new Color(255, 255, 255, 170));
        JLabel dbValue = new JLabel(Db.describe());
        dbValue.setFont(UiTheme.FONT_SMALL);
        dbValue.setForeground(Color.WHITE);
        dbCard.add(dbTitle, BorderLayout.NORTH);
        dbCard.add(dbValue, BorderLayout.CENTER);
        dbCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        dbCard.setMaximumSize(new Dimension(320, 46));
        brand.add(dbCard);
        return brand;
    }

    private JPanel buildForm() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(64, 56, 40, 56));

        JLabel h1 = new JLabel("欢迎登录");
        h1.setFont(new Font(UiTheme.FONT_NAME, Font.BOLD, 26));
        h1.setForeground(UiTheme.TEXT);
        h1.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(h1);
        panel.add(Box.createVerticalStrut(6));

        JLabel sub = new JLabel("使用学号 / 工号登录，学生、驿站、管理员通用");
        sub.setFont(UiTheme.FONT_SMALL);
        sub.setForeground(UiTheme.MUTED);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(sub);
        panel.add(Box.createVerticalStrut(26));

        panel.add(fieldLabel("账号（学号 / 工号）"));
        accountField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        accountField.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(accountField);
        panel.add(Box.createVerticalStrut(14));

        panel.add(fieldLabel("密码"));
        passwordField.setFont(UiTheme.FONT);
        passwordField.setForeground(UiTheme.TEXT);
        passwordField.setBackground(Color.WHITE);
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                new javax.swing.border.LineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        passwordField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        passwordField.setAlignmentX(Component.LEFT_ALIGNMENT);
        passwordField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    doLogin();
                }
            }
        });
        panel.add(passwordField);
        panel.add(Box.createVerticalStrut(8));

        errorLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(errorLabel);
        panel.add(Box.createVerticalStrut(14));

        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loginButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginButton.addActionListener(e -> doLogin());
        panel.add(loginButton);
        panel.add(Box.createVerticalStrut(18));

        JPanel demo = new JPanel();
        demo.setLayout(new BoxLayout(demo, BoxLayout.Y_AXIS));
        demo.setBackground(new Color(0xF8, 0xFA, 0xFD));
        demo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        demo.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        JLabel demoTitle = new JLabel("演示账号（密码都是 123456）");
        demoTitle.setFont(UiTheme.FONT_SMALL_BOLD);
        demoTitle.setForeground(UiTheme.MUTED);
        demoTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.add(demoTitle);
        demo.add(Box.createVerticalStrut(6));
        JLabel demoText1 = new JLabel("学生 2025950244（向宇阳）·  驿站 W001");
        demoText1.setFont(UiTheme.FONT_SMALL);
        demoText1.setForeground(UiTheme.TEXT);
        demoText1.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.add(demoText1);
        JLabel demoText2 = new JLabel("管理员 admin");
        demoText2.setFont(UiTheme.FONT_SMALL);
        demoText2.setForeground(UiTheme.TEXT);
        demoText2.setAlignmentX(Component.LEFT_ALIGNMENT);
        demo.add(demoText2);
        panel.add(demo);
        panel.add(Box.createVerticalGlue());
        return panel;
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UiTheme.FONT_SMALL_BOLD);
        l.setForeground(UiTheme.MUTED);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        return l;
    }

    private void doLogin() {
        errorLabel.setText(" ");
        String account = accountField.getText();
        String password = new String(passwordField.getPassword());
        loginButton.setEnabled(false);
        try {
            User user = auth.login(account, password);
            MainFrame frame = new MainFrame(user, service, auth);
            frame.setVisible(true);
            dispose();
        } catch (BusinessException e) {
            errorLabel.setText(e.getMessage());
        } catch (RuntimeException e) {
            errorLabel.setText("登录失败：" + e.getMessage());
        } finally {
            loginButton.setEnabled(true);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
