package forum.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;

/** Shared visual helpers for the Swing client and administration screens. */
final class ForumTheme {
    static final Color CANVAS = new Color(241, 247, 255);
    static final Color SURFACE = Color.WHITE;
    static final Color INK = new Color(19, 44, 79);
    static final Color MUTED = new Color(66, 93, 126);
    static final Color ACCENT = new Color(26, 91, 181);
    static final Color ACCENT_DARK = new Color(18, 66, 137);
    static final Color ACCENT_SOFT = new Color(226, 239, 255);
    static final Color LINE = new Color(205, 222, 243);
    static final Color GREEN = new Color(34, 144, 91);
    static final Color ERROR = new Color(163, 38, 54);

    private ForumTheme() { }

    static JPanel card() {
        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = smoothGraphics(graphics);
                g.setColor(SURFACE);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.setColor(LINE);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 18, 16, 18));
        return panel;
    }

    static JLabel heading(String text, float size) {
        JLabel label = new JLabel(text);
        label.setForeground(INK);
        label.setFont(label.getFont().deriveFont(Font.BOLD, size));
        return label;
    }

    static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }

    static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        stylePrimaryButton(button);
        return button;
    }

    static void stylePrimaryButton(JButton button) {
        styleButton(button, true);
    }

    static JButton softButton(String text) {
        JButton button = new JButton(text);
        styleSoftButton(button);
        return button;
    }

    static void styleSoftButton(JButton button) {
        styleButton(button, false);
    }

    static JButton textButton(String text) {
        JButton button = new JButton(text);
        button.setForeground(ACCENT_DARK);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 12f));
        button.setContentAreaFilled(false);
        button.setBorder(new EmptyBorder(3, 4, 3, 4));
        return button;
    }

    private static void styleButton(JButton button, boolean primary) {
        button.setUI(new BasicButtonUI() {
            @Override public void paint(Graphics graphics, JComponent component) {
                ButtonModel model = button.getModel();
                boolean active = model.isPressed() && model.isArmed();
                Graphics2D g = smoothGraphics(graphics);
                Color fill = !model.isEnabled() ? CANVAS
                        : primary ? (model.isRollover() || active ? ACCENT_DARK : ACCENT)
                        : (model.isRollover() || active ? ACCENT_SOFT : SURFACE);
                g.setColor(fill);
                g.fillRoundRect(0, 0, button.getWidth() - 1, button.getHeight() - 1, 12, 12);
                g.setColor(button.hasFocus() ? (primary ? Color.WHITE : ACCENT) : primary && model.isEnabled() ? fill : LINE);
                int inset = button.hasFocus() && primary ? 3 : 0;
                g.drawRoundRect(inset, inset, button.getWidth() - 1 - 2 * inset,
                        button.getHeight() - 1 - 2 * inset, 12, 12);
                g.dispose();
                super.paint(graphics, component);
            }
        });
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setForeground(primary ? Color.WHITE : INK);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setRolloverEnabled(true);
        button.setFocusPainted(true);
        button.setBorder(new EmptyBorder(9, 12, 9, 12));
    }

    private static Graphics2D smoothGraphics(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return copy;
    }

    static void styleAuthCard(JPanel root, JPanel card, JLabel title, JTextArea feedback) {
        root.setLayout(new GridBagLayout());
        root.setBackground(CANVAS);
        root.setBorder(new EmptyBorder(20, 20, 20, 20));
        root.add(card);
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(20, 22, 16, 22)));
        title.setForeground(INK);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 24f));
        feedback.setOpaque(false);
        feedback.setForeground(MUTED);
        feedback.setFont(title.getFont().deriveFont(Font.PLAIN, 12f));
        feedback.setRows(2);
        feedback.setColumns(32);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setEditable(false);
        feedback.setFocusable(false);
        feedback.getAccessibleContext().setAccessibleName("Thông báo");
    }

    static JScrollPane feedbackScroll(JTextArea feedback) {
        JScrollPane scroll = new JScrollPane(feedback);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    static JPanel fieldRow(JLabel label, JTextField field, int columns) {
        JPanel row = new JPanel(new BorderLayout(0, 6));
        row.setOpaque(false);
        label.setLabelFor(field);
        label.setForeground(INK);
        styleField(field);
        field.setColumns(columns);
        row.add(label, BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    static void feedback(JTextArea target, String message, boolean error) {
        target.setForeground(error ? ERROR : MUTED);
        target.setText(message);
        target.setToolTipText(message == null || message.isBlank() ? null : message);
    }

    static String requestError(Throwable failure, String fallback) {
        Throwable cause = failure instanceof java.util.concurrent.ExecutionException && failure.getCause() != null
                ? failure.getCause() : failure;
        if (cause instanceof ConnectException) return "Không kết nối được máy chủ. Kiểm tra địa chỉ, cổng và trạng thái Server.";
        if (cause instanceof SocketTimeoutException) return "Máy chủ phản hồi quá lâu. Hãy thử lại.";
        if (cause instanceof UnknownHostException) return "Không tìm thấy địa chỉ máy chủ.";
        String reason = cause.getMessage();
        if (reason == null || reason.isBlank()) return fallback;
        if (reason.startsWith("Access denied for user") || reason.startsWith("Unknown database")) {
            return "Máy chủ chưa kết nối được cơ sở dữ liệu. Hãy kiểm tra cấu hình MySQL trên máy Server.";
        }
        return reason;
    }

    static void styleField(JComponent component) {
        component.setFont(component.getFont().deriveFont(14f));
        component.setForeground(INK);
        component.setBackground(SURFACE);
        component.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(9, 11, 9, 11)));
        component.setToolTipText(component.getToolTipText());
        if (component instanceof JTextField field) field.setColumns(Math.max(field.getColumns(), 16));
    }

    static JLabel avatar(String name, int size) {
        String initials = initials(name);
        JLabel avatar = new JLabel(initials, JLabel.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(ACCENT_SOFT);
        avatar.setForeground(ACCENT_DARK);
        avatar.setFont(avatar.getFont().deriveFont(Font.BOLD, Math.max(12f, size * .34f)));
        avatar.setPreferredSize(new java.awt.Dimension(size, size));
        avatar.setMinimumSize(new java.awt.Dimension(size, size));
        avatar.setBorder(BorderFactory.createLineBorder(LINE));
        avatar.getAccessibleContext().setAccessibleName("Ảnh đại diện chữ cái của " + name);
        return avatar;
    }

    static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String a = parts[0].substring(0, 1);
        String b = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase(java.util.Locale.ROOT);
    }
}
