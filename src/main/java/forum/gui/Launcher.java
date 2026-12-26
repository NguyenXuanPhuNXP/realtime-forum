package forum.gui;

import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;

public class Launcher {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String mode = args.length == 0 ? chooseMode() : args[0].trim().toLowerCase(java.util.Locale.ROOT);
            if (mode == null || "cancel".equals(mode)) return;
            if ("server".equals(mode)) {
                ServerFrame server = new ServerFrame();
                server.setVisible(true);
                server.startServer();
            } else if ("client".equals(mode)) {
                new LoginFrame().setVisible(true);
            } else {
                JOptionPane.showMessageDialog(null,
                        "Tham số không hợp lệ. Dùng 'server' hoặc 'client'.",
                        "Realtime Forum", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static String chooseMode() {
        Object[] options = {"Khởi chạy Server", "Mở đăng nhập Client", "Hủy"};
        int choice = JOptionPane.showOptionDialog(null,
                "Chọn chức năng chạy trên máy này. Máy chủ LAN chọn Server; máy người dùng chọn Client.",
                "Realtime Forum · Chọn chế độ",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]);
        return switch (choice) {
            case 0 -> "server";
            case 1 -> "client";
            default -> "cancel";
        };
    }
}
