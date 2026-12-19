package com.campus.express.ui.panel;

import com.campus.express.exception.BusinessException;
import com.campus.express.model.Parcel;
import com.campus.express.model.PickupTask;
import com.campus.express.model.User;
import com.campus.express.service.ExpressService;
import com.campus.express.ui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;

/** 发布代取委托弹窗：选包裹 -> 选计费方式 -> 看酬金 -> 发布。 */
public class PublishTaskDialog extends JDialog {
    private final ExpressService service;
    private final User user;
    private final List<Parcel> candidates = new ArrayList<>();
    private final JComboBox<String> parcelBox = new JComboBox<>();
    private final JComboBox<String> feeBox;
    private final JLabel rewardLabel = new JLabel("¥0");
    private final JTextField noteField = UiTheme.field(20);
    private boolean published;

    private PublishTaskDialog(Component parent, ExpressService service, User user, Parcel preselect) {
        super(javax.swing.SwingUtilities.getWindowAncestor(parent), "发布代取委托", ModalityType.APPLICATION_MODAL);
        this.service = service;
        this.user = user;
        this.feeBox = UiTheme.combo(service.feeTypeNames());

        for (Parcel p : service.myParcels(user.getUserNo())) {
            boolean busy = service.tasks().findActiveByParcel(p.getId()).isPresent();
            if (p.getStatus().isWaiting() && !busy) {
                candidates.add(p);
                parcelBox.addItem(p.getTrackingNo() + "  ·  " + p.getStation() + "  ·  " + p.getWeight() + "kg");
            }
        }
        if (preselect != null && candidates.contains(preselect)) {
            parcelBox.setSelectedIndex(candidates.indexOf(preselect));
        }

        setSize(560, 470);
        setLocationRelativeTo(parent);
        setContentPane(buildContent());
        updateReward();
        parcelBox.addActionListener(e -> updateReward());
        feeBox.addActionListener(e -> updateReward());
    }

    public static boolean open(Component parent, ExpressService service, User user, Parcel preselect) {
        PublishTaskDialog dialog = new PublishTaskDialog(parent, service, user, preselect);
        if (dialog.candidates.isEmpty()) {
            StringBuilder sb = new StringBuilder("当前没有可发布代取的包裹。\n\n");
            java.util.List<Parcel> mine = service.myParcels(user.getUserNo());
            if (mine.isEmpty()) {
                sb.append("你名下还没有包裹，等驿站入库后才能发布。\n");
            } else {
                for (Parcel p : mine) {
                    if (!p.getStatus().isWaiting()) {
                        continue;
                    }
                    var active = service.tasks().findActiveByParcel(p.getId());
                    if (active.isPresent()) {
                        sb.append("· ").append(p.getTrackingNo()).append("：已发布过委托 ")
                                .append(active.get().getId()).append("（")
                                .append(active.get().getStatus().label()).append("）\n");
                    }
                }
            }
            sb.append("\n规则：包裹要处于「站内待取 / 超时滞留」，且没有进行中的代取委托。\n")
                    .append("已有委托可以先到「我的委托」里取消，再重新发布。");
            JOptionPane.showMessageDialog(parent, sb.toString(), "提示", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        dialog.setVisible(true);
        return dialog.published;
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UiTheme.BG);
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 16, 18));

        JPanel card = UiTheme.card(new BorderLayout(0, 16));
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JLabel title = UiTheme.title("发布代取委托");
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(4));
        JLabel hint = UiTheme.hint("其他同学在「代取大厅」接单，送达后你确认完成；取消委托会扣 3 分信誉。");
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.add(hint);
        card.add(head, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        gc.anchor = GridBagConstraints.WEST;
        gc.insets = new Insets(0, 0, 10, 12);
        form.add(label("选择包裹"), gc);
        gc.gridy++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        parcelBox.setFont(UiTheme.FONT);
        parcelBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER, 1, true),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        form.add(parcelBox, gc);

        gc.gridy++;
        gc.fill = GridBagConstraints.NONE;
        gc.weightx = 0;
        form.add(label("计费方式"), gc);
        gc.gridy++;
        form.add(feeBox, gc);

        gc.gridy++;
        form.add(label("预计酬金"), gc);
        gc.gridy++;
        rewardLabel.setFont(new java.awt.Font(UiTheme.FONT_NAME, java.awt.Font.BOLD, 26));
        rewardLabel.setForeground(UiTheme.PRIMARY);
        form.add(rewardLabel, gc);

        gc.gridy++;
        form.add(label("备注（送到哪里 / 什么时候要）"), gc);
        gc.gridy++;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.weightx = 1;
        form.add(noteField, gc);
        card.add(form, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        JButton cancel = UiTheme.ghost("取消");
        cancel.addActionListener(e -> dispose());
        JButton ok = UiTheme.primary("确认发布");
        ok.addActionListener(e -> publish());
        JPanel right = UiTheme.row(10);
        right.add(cancel);
        right.add(ok);
        footer.add(right, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        root.add(card, BorderLayout.CENTER);
        return root;
    }

    private JLabel label(String text) {
        return UiTheme.label(text, UiTheme.FONT_SMALL_BOLD, UiTheme.MUTED);
    }

    private void updateReward() {
        int index = parcelBox.getSelectedIndex();
        if (index < 0 || index >= candidates.size()) {
            rewardLabel.setText("—");
            return;
        }
        double reward = service.estimateReward(candidates.get(index), (String) feeBox.getSelectedItem());
        rewardLabel.setText(UiTheme.money(reward));
        rewardLabel.setPreferredSize(new Dimension(140, 34));
    }

    private void publish() {
        int index = parcelBox.getSelectedIndex();
        if (index < 0 || index >= candidates.size()) {
            JOptionPane.showMessageDialog(this, "请选择要代取的包裹", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            PickupTask task = service.publishTask(user.getUserNo(), candidates.get(index).getId(),
                    (String) feeBox.getSelectedItem(), noteField.getText());
            published = true;
            JOptionPane.showMessageDialog(this,
                    "委托已发布：" + task.getId() + "\n运单号：" + task.getTrackingNo() + "\n酬金：" + UiTheme.money(task.getReward()),
                    "发布成功", JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (BusinessException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "发布失败", JOptionPane.WARNING_MESSAGE);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, "发布失败：" + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
}
