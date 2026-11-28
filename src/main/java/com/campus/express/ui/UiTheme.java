package com.campus.express.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.LineBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 统一视觉风格：颜色、字体、圆角卡片、扁平按钮、表格样式。 */
public final class UiTheme {
    public static final Color PRIMARY = new Color(0x25, 0x63, 0xEB);
    public static final Color PRIMARY_DARK = new Color(0x1D, 0x4E, 0xD8);
    public static final Color PRIMARY_SOFT = new Color(0xE8, 0xF0, 0xFE);
    public static final Color BG = new Color(0xF4, 0xF6, 0xFB);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x0F, 0x17, 0x2A);
    public static final Color MUTED = new Color(0x64, 0x74, 0x8B);
    public static final Color BORDER = new Color(0xE2, 0xE8, 0xF0);
    public static final Color SUCCESS = new Color(0x15, 0x9F, 0x4B);
    public static final Color WARNING = new Color(0xC2, 0x6A, 0x05);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);

    public static final String FONT_NAME = "Microsoft YaHei UI";
    public static final Font FONT = new Font(FONT_NAME, Font.PLAIN, 14);
    public static final Font FONT_BOLD = new Font(FONT_NAME, Font.BOLD, 14);
    public static final Font FONT_SMALL = new Font(FONT_NAME, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_NAME, Font.BOLD, 12);
    public static final Font FONT_H1 = new Font(FONT_NAME, Font.BOLD, 24);
    public static final Font FONT_H2 = new Font(FONT_NAME, Font.BOLD, 18);

    private static final Map<String, Color[]> PILL_COLORS = new ConcurrentHashMap<>();

    static {
        PILL_COLORS.put("站内待取", new Color[]{new Color(0xE8, 0xF0, 0xFE), PRIMARY_DARK});
        PILL_COLORS.put("代取中", new Color[]{new Color(0xED, 0xE9, 0xFE), new Color(0x6D, 0x28, 0xD9)});
        PILL_COLORS.put("已取件", new Color[]{new Color(0xE7, 0xF8, 0xEE), new Color(0x15, 0x80, 0x3D)});
        PILL_COLORS.put("超时滞留", new Color[]{new Color(0xFE, 0xE7, 0xE7), new Color(0xB9, 0x1C, 0x1C)});
        PILL_COLORS.put("已退回", new Color[]{new Color(0xF1, 0xF5, 0xF9), new Color(0x47, 0x55, 0x69)});
        PILL_COLORS.put("待接单", new Color[]{new Color(0xFE, 0xF3, 0xC7), new Color(0x92, 0x40, 0x0E)});
        PILL_COLORS.put("已接单", new Color[]{new Color(0xE8, 0xF0, 0xFE), PRIMARY_DARK});
        PILL_COLORS.put("已完成", new Color[]{new Color(0xE7, 0xF8, 0xEE), new Color(0x15, 0x80, 0x3D)});
        PILL_COLORS.put("已取消", new Color[]{new Color(0xF1, 0xF5, 0xF9), new Color(0x47, 0x55, 0x69)});
        PILL_COLORS.put("学生", new Color[]{new Color(0xE8, 0xF0, 0xFE), PRIMARY_DARK});
        PILL_COLORS.put("驿站工作人员", new Color[]{new Color(0xED, 0xE9, 0xFE), new Color(0x6D, 0x28, 0xD9)});
        PILL_COLORS.put("系统管理员", new Color[]{new Color(0xFE, 0xF3, 0xC7), new Color(0x92, 0x40, 0x0E)});
    }

    private UiTheme() {
    }

    public static void install() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // 用系统默认外观也能跑
        }
        UIManager.put("control", BG);
        UIManager.put("Panel.background", BG);
        UIManager.put("Table.alternateRowColor", new Color(0xFA, 0xFB, 0xFE));
        UIManager.put("Table.showGrid", Boolean.FALSE);
        UIManager.put("TableHeader.background", CARD);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("Table.selectionBackground", PRIMARY_SOFT);
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("ScrollPane.background", CARD);
        UIManager.put("Viewport.background", CARD);
        UIManager.put("OptionPane.messageFont", FONT);
        UIManager.put("OptionPane.buttonFont", FONT_BOLD);
        UIManager.put("TextField.font", FONT);
        UIManager.put("Label.font", FONT);
        UIManager.put("ComboBox.font", FONT);
        UIManager.put("Button.font", FONT_BOLD);
        for (Object key : UIManager.getDefaults().keySet()) {
            Object value = UIManager.get(key);
            if (value instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(FONT));
            }
        }
    }

    // ------------------------------------------------------------ 基础组件

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) {
        return label(text, FONT_H2, TEXT);
    }

    public static JLabel hint(String text) {
        return label(text, FONT_SMALL, MUTED);
    }

    public static JTextField field(int columns) {
        JTextField f = new JTextField(columns);
        f.setFont(FONT);
        f.setForeground(TEXT);
        f.setBackground(Color.WHITE);
        f.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        f.setCaretColor(PRIMARY);
        return f;
    }

    @SuppressWarnings("unchecked")
    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(FONT);
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT);
        box.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));
        return box;
    }

    public static JPanel card(java.awt.LayoutManager layout) {
        JPanel p = new RoundedPanel(CARD, 14, BORDER);
        p.setLayout(layout);
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        return p;
    }

    public static JPanel row(int gap) {
        JPanel p = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, gap, 0));
        p.setOpaque(false);
        return p;
    }

    public static JPanel pageTitle(String main, String sub) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new javax.swing.BoxLayout(p, javax.swing.BoxLayout.Y_AXIS));
        JLabel title = title(main);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        p.add(title);
        p.add(hint(sub));
        return p;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(CARD);
        sp.setBackground(CARD);
        return sp;
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table.setFont(FONT);
        table.setForeground(TEXT);
        table.setBackground(CARD);
        table.setRowHeight(34);
        table.setShowGrid(false);
        table.setIntercellSpacing(new java.awt.Dimension(0, 0));
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(TEXT);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(false);
        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SMALL_BOLD);
        header.setForeground(MUTED);
        header.setBackground(CARD);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        header.setPreferredSize(new java.awt.Dimension(0, 38));
        header.setReorderingAllowed(false);
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                                    boolean focus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setBackground(CARD);
                setForeground(MUTED);
                setFont(FONT_SMALL_BOLD);
                return this;
            }
        };
        for (int i = 0; i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setHeaderRenderer(headerRenderer);
            table.getColumnModel().getColumn(i).setCellRenderer(new PillRenderer());
        }
        table.getModel().addTableModelListener(e -> fitColumns(table));
        return table;
    }

    /** 按表头和内容自动调整列宽，避免「运单号」被截成省略号。 */
    public static void fitColumns(JTable table) {
        if (table.getColumnModel().getColumnCount() == 0) {
            return;
        }
        java.awt.FontMetrics fm = table.getFontMetrics(FONT);
        for (int c = 0; c < table.getColumnModel().getColumnCount(); c++) {
            javax.swing.table.TableColumn column = table.getColumnModel().getColumn(c);
            int width = fm.stringWidth(String.valueOf(column.getHeaderValue())) + 44;
            for (int r = 0; r < table.getRowCount(); r++) {
                Object value = table.getValueAt(r, c);
                if (value != null) {
                    width = Math.max(width, fm.stringWidth(value.toString()) + 40);
                }
            }
            column.setPreferredWidth(Math.min(width, 380));
        }
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
    }

    public static void emptyHint(JTable table, String text) {
        table.putClientProperty("emptyHint", text);
    }

    // ------------------------------------------------------------ 按钮

    public static JButton primary(String text) {
        return new FlatButton(text, PRIMARY, Color.WHITE, PRIMARY_DARK);
    }

    public static JButton ghost(String text) {
        return new FlatButton(text, Color.WHITE, TEXT, BORDER);
    }

    public static JButton danger(String text) {
        return new FlatButton(text, new Color(0xFE, 0xE7, 0xE7), DANGER, new Color(0xFE, 0xCA, 0xCA));
    }

    public static String money(double value) {
        return "¥" + (Math.round(value * 10) / 10.0);
    }

    /** 圆角卡片面板。 */
    public static class RoundedPanel extends JPanel {
        private final Color fill;
        private final int radius;
        private final Color stroke;

        public RoundedPanel(Color fill, int radius, Color stroke) {
            this.fill = fill;
            this.radius = radius;
            this.stroke = stroke;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (stroke != null) {
                g2.setColor(stroke);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** 扁平圆角按钮（带 hover 效果）。 */
    public static class FlatButton extends JButton {
        private final Color bg;
        private final Color fg;
        private final Color hover;
        private boolean over;

        public FlatButton(String text, Color bg, Color fg, Color hover) {
            super(text);
            this.bg = bg;
            this.fg = fg;
            this.hover = hover;
            setForeground(fg);
            setFont(FONT_BOLD);
            setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    over = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    over = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(over ? hover : bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** 状态胶囊：把「站内待取 / 已取件 / 待接单」渲染成彩色小标签。 */
    public static class PillRenderer extends DefaultTableCellRenderer {
        @Override
        public java.awt.Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                boolean focus, int row, int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            String text = value == null ? "" : value.toString();
            Color[] colors = PILL_COLORS.get(text);
            label.setOpaque(false);
            label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
            label.setFont(FONT);
            if (colors != null) {
                label.setForeground(colors[1]);
                label.setIcon(new PillIcon(text, colors[0], colors[1]));
                label.setText("");
                label.setIconTextGap(0);
            } else {
                label.setForeground(selected ? TEXT : TEXT);
                label.setIcon(null);
                label.setText(text);
            }
            return label;
        }
    }

    /** 分段切换控件：替代 JTabbedPane，风格和导航一致。 */
    public static class Segmented extends JPanel {
        private final java.util.List<SegButton> buttons = new java.util.ArrayList<>();

        public Segmented(String[] labels, java.util.function.IntConsumer onChange) {
            setOpaque(false);
            setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
            for (int i = 0; i < labels.length; i++) {
                final int index = i;
                SegButton button = new SegButton(labels[i]);
                button.addActionListener(e -> {
                    select(index);
                    onChange.accept(index);
                });
                buttons.add(button);
                add(button);
            }
            select(0);
        }

        public void select(int index) {
            for (int i = 0; i < buttons.size(); i++) {
                buttons.get(i).setActive(i == index);
            }
        }
    }

    private static class SegButton extends JButton {
        private boolean active;
        private boolean hover;

        SegButton(String text) {
            super(text);
            setFont(FONT_BOLD);
            setForeground(MUTED);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER, 1, true),
                    BorderFactory.createEmptyBorder(7, 16, 7, 16)));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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

        void setActive(boolean value) {
            this.active = value;
            setForeground(value ? PRIMARY : MUTED);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(active ? PRIMARY_SOFT : (hover ? new Color(0xF1, 0xF5, 0xF9) : Color.WHITE));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PillIcon implements javax.swing.Icon {
        private final Color bg;
        private final Color fg;
        private final String text;

        PillIcon(String text, Color bg, Color fg) {
            this.text = text;
            this.bg = bg;
            this.fg = fg;
        }

        @Override
        public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(FONT_SMALL);
            int w = g2.getFontMetrics().stringWidth(text) + 20;
            int h = 24;
            g2.setColor(bg);
            g2.fillRoundRect(x, y, w, h, h, h);
            g2.setColor(fg);
            g2.drawString(text, x + 10, y + 17);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            java.awt.FontMetrics fm = new JLabel().getFontMetrics(FONT_SMALL);
            return fm.stringWidth(text) + 20;
        }

        @Override
        public int getIconHeight() {
            return 24;
        }
    }
}
