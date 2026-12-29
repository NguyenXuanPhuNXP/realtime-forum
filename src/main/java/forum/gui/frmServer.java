package forum.gui;
import forum.server.ForumServer;
import javax.swing.*;
import java.awt.*;

public class frmServer extends javax.swing.JFrame {
    private ForumServer server;

    //GEN-BEGIN:variables
    private JLabel jLabel1, jLabel2, lblStatus;
    private JTextField txtTcp, txtWs;
    private JButton btnStart, btnStop;
    private JTextArea txtLog;
    private JPanel rootPanel, topPanel;
    private JScrollPane logScrollPane;
    //GEN-END:variables

    public frmServer() { initComponents(); setLocationRelativeTo(null); }
    public void log(String s) { SwingUtilities.invokeLater(() -> txtLog.append(s + "\n")); }
    public void startServer() {
        try {
            int t = Integer.parseInt(txtTcp.getText()), w = Integer.parseInt(txtWs.getText());
            server = new ForumServer(t, w, this); server.start();
            btnStart.setEnabled(false); btnStop.setEnabled(true); lblStatus.setText("Đang chạy");
        } catch (Exception e) { JOptionPane.showMessageDialog(this, e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE); }
    }
    private void stop() { if (server != null) server.stop(); btnStart.setEnabled(true); btnStop.setEnabled(false); lblStatus.setText("Đã dừng"); }

//GEN-BEGIN:initComponents
    private void initComponents() {
        jLabel1 = new JLabel("Cổng TCP:"); txtTcp = new JTextField("5050");
        jLabel2 = new JLabel("Cổng WebSocket:"); txtWs = new JTextField("5051");
        btnStart = new JButton("Khởi động server"); btnStop = new JButton("Dừng");
        lblStatus = new JLabel("Chưa chạy"); txtLog = new JTextArea(15, 55); txtLog.setEditable(false);
        rootPanel = new JPanel(new BorderLayout());
        btnStart.addActionListener(e -> startServer()); btnStop.addActionListener(e -> stop()); btnStop.setEnabled(false);
        topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        topPanel.add(jLabel1); topPanel.add(txtTcp); topPanel.add(jLabel2); topPanel.add(txtWs);
        topPanel.add(btnStart); topPanel.add(btnStop); topPanel.add(lblStatus);
        rootPanel.add(topPanel, BorderLayout.NORTH);
        logScrollPane = new JScrollPane(txtLog); rootPanel.add(logScrollPane, BorderLayout.CENTER);
        setContentPane(rootPanel); setTitle("Realtime Forum - Server");
        setDefaultCloseOperation(EXIT_ON_CLOSE); pack();
    }
//GEN-END:initComponents
}

