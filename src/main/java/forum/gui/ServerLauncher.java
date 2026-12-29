package forum.gui;

import javax.swing.SwingUtilities;

/** Separate NetBeans entry point for starting only the LAN server. */
public final class ServerLauncher {
    private ServerLauncher() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            frmServer server = new frmServer();
            server.setVisible(true);
            server.startServer();
        });
    }
}
