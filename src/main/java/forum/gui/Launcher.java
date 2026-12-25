package forum.gui;

import javax.swing.SwingUtilities;

public class Launcher {
    public static void main(String[] args) {
        boolean clientOnly = args.length > 0 && "client".equalsIgnoreCase(args[0]);
        boolean serverOnly = args.length > 0 && "server".equalsIgnoreCase(args[0]);
        SwingUtilities.invokeLater(() -> {
            if (!clientOnly) {
                ServerFrame server = new ServerFrame();
                server.setVisible(true);
                server.startServer();
            }
            if (!serverOnly) new LoginFrame().setVisible(true);
        });
    }
}
