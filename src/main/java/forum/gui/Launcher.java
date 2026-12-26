package forum.gui;

import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;

public class Launcher {
    public static void main(String[] args) {
        String mode = args.length == 0 ? "client" : args[0].trim().toLowerCase(java.util.Locale.ROOT);
        SwingUtilities.invokeLater(() -> {
            if ("client".equals(mode)) {
                new LoginFrame().setVisible(true);
            } else if ("server".equals(mode)) {
                ServerFrame server = new ServerFrame();
                server.setVisible(true);
                server.startServer();
            } else {
                JOptionPane.showMessageDialog(null,
                        "Tham số không hợp lệ. Dùng 'client' hoặc 'server'.",
                        "Realtime Forum", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
