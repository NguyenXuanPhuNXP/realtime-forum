package forum.gui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Shared visual helpers for the Swing client and administration screens. */
final class ForumTheme {
    static final Color CANVAS = new Color(244, 247, 252);
    static final Color SURFACE = Color.WHITE;
    static final Color INK = new Color(26, 37, 60);
    static final Color MUTED = new Color(99, 112, 136);
    static final Color ACCENT = new Color(68, 88, 224);
    static final Color ACCENT_DARK = new Color(49, 67, 191);
    static final Color ACCENT_SOFT = new Color(235, 238, 255);
    static final Color LINE = new Color(223, 229, 239);
    static final Color GREEN = new Color(34, 144, 91);

    private ForumTheme() { }

    static JPanel surfacePanel() {
        JPanel panel = new JPanel();
        panel.setBackground(SURFACE);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(16, 18, 16, 18)));
        return panel;
    }

    static JPanel card() {
        JPanel panel = surfacePanel();
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(16, 18, 16, 18)));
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
        button.setFont(button.getFont().deriveFont(Font.BOLD, 13f));
        button.setForeground(Color.WHITE);
        button.setBackground(ACCENT);
        button.setFocusPainted(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT_DARK), new EmptyBorder(8, 14, 8, 14)));
        button.setMargin(new Insets(5, 10, 5, 10));
        return button;
    }

    static JButton softButton(String text) {
        JButton button = new JButton(text);
        button.setFont(button.getFont().deriveFont(Font.BOLD, 12f));
        button.setForeground(INK);
        button.setBackground(SURFACE);
        button.setFocusPainted(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE), new EmptyBorder(7, 11, 7, 11)));
        button.setMargin(new Insets(4, 8, 4, 8));
        return button;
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
        avatar.setBorder(BorderFactory.createLineBorder(new Color(211, 219, 248)));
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
