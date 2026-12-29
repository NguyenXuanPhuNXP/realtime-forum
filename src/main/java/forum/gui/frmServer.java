package forum.gui;

import forum.server.ForumServer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.net.BindException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

public class frmServer extends JFrame {
    private static final DateTimeFormatter LOG_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private ForumServer server;
    private boolean busy;

    public frmServer() {
        initComponents();
        ForumTheme.stylePrimaryButton(btnStart);
        ForumTheme.styleSoftButton(btnStop);
        btnStart.addActionListener(e -> startServer());
        btnStop.addActionListener(e -> stopServer());
        getRootPane().setDefaultButton(btnStart);
        setMinimumSize(new Dimension(660, 400));
        setLocationRelativeTo(null);
    }

    public void log(String message) {
        String line = LocalTime.now().format(LOG_TIME) + "  " + message + "\n";
        SwingUtilities.invokeLater(() -> {
            JScrollBar scroll = logScrollPane.getVerticalScrollBar();
            boolean follow = scroll.getValue() + scroll.getVisibleAmount() >= scroll.getMaximum() - 4;
            txtLog.append(line);
            if (follow) txtLog.setCaretPosition(txtLog.getDocument().getLength());
        });
    }

    public void startServer() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::startServer);
            return;
        }
        if (busy || server != null) return;
        int tcp;
        int ws;
        try {
            tcp = readPort(txtTcp, "TCP");
            ws = readPort(txtWs, "WebSocket");
            if (tcp == ws) throw new IllegalArgumentException("Cổng TCP và WebSocket phải khác nhau.");
        } catch (IllegalArgumentException error) {
            showFailure(error.getMessage());
            return;
        }
        busy = true;
        showState("Đang khởi động…", ForumTheme.ACCENT_DARK);
        log("Khởi động trên cổng TCP " + tcp + " và WebSocket " + ws);
        new SwingWorker<ForumServer, Void>() {
            @Override protected ForumServer doInBackground() throws Exception {
                ForumServer candidate = new ForumServer(tcp, ws, frmServer.this);
                try {
                    candidate.start();
                    return candidate;
                } catch (Exception error) {
                    candidate.stop();
                    throw error;
                }
            }

            @Override protected void done() {
                busy = false;
                try {
                    server = get();
                    showState("Đang chạy", new Color(0x146746));
                } catch (Exception error) {
                    String reason = error.getCause() instanceof BindException
                            ? "Một trong hai cổng đang được sử dụng. Hãy kiểm tra cổng TCP và WebSocket."
                            : ForumTheme.requestError(error, "Không thể khởi động máy chủ.");
                    showFailure(reason);
                }
            }
        }.execute();
    }

    private void stopServer() {
        if (busy || server == null) return;
        busy = true;
        ForumServer active = server;
        showState("Đang dừng…", ForumTheme.ACCENT_DARK);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                active.stop();
                return null;
            }

            @Override protected void done() {
                busy = false;
                try {
                    get();
                    server = null;
                    showState("Đã dừng", ForumTheme.MUTED);
                } catch (Exception error) {
                    showFailure(ForumTheme.requestError(error, "Không thể dừng máy chủ."));
                }
            }
        }.execute();
    }

    private static int readPort(JTextField field, String name) {
        try {
            int port = Integer.parseInt(field.getText().trim());
            if (port >= 1 && port <= 65535) return port;
        } catch (NumberFormatException ignored) {
            // Report the same valid range for nonnumeric values.
        }
        field.requestFocusInWindow();
        field.selectAll();
        throw new IllegalArgumentException("Cổng " + name + " phải là số từ 1 đến 65535.");
    }

    private void showFailure(String message) {
        showState("Có lỗi", ForumTheme.ERROR);
        lblStatus.setToolTipText(message);
        log(message);
    }

    private void showState(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
        lblStatus.setToolTipText(null);
        btnStart.setEnabled(!busy && server == null);
        btnStop.setEnabled(!busy && server != null);
        txtTcp.setEditable(!busy && server == null);
        txtWs.setEditable(!busy && server == null);
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Máy chủ");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel();
        header = new JPanel();
        heading = new JLabel();
        lblStatus = new JLabel();
        controls = new JPanel();
        ports = new JPanel();
        tcpLabel = new JLabel();
        txtTcp = new JTextField();
        wsLabel = new JLabel();
        txtWs = new JTextField();
        actions = new JPanel();
        btnStart = new JButton();
        btnStop = new JButton();
        logPanel = new JPanel();
        logTitle = new JLabel();
        logScrollPane = new JScrollPane();
        txtLog = new JTextArea();

        rootPanel.setBackground(new Color(0xf1f7ff));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        rootPanel.setLayout(new BorderLayout(0, 16));
        rootPanel.add(header, BorderLayout.NORTH);
        rootPanel.add(logPanel, BorderLayout.CENTER);

        header.setOpaque(false);
        header.setLayout(new BorderLayout(12, 8));
        header.add(heading, BorderLayout.WEST);
        header.add(lblStatus, BorderLayout.EAST);
        header.add(controls, BorderLayout.SOUTH);

        heading.setText("Máy chủ diễn đàn");
        heading.setForeground(new Color(0x132c4f));
        heading.setFont(new Font("Dialog", 1, 27));

        lblStatus.setText("Chưa chạy");
        lblStatus.setForeground(new Color(0x425d7e));
        lblStatus.setFont(new Font("Dialog", 1, 13));
        lblStatus.setOpaque(true);
        lblStatus.setBackground(new Color(0xe2efff));
        lblStatus.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        controls.setBackground(new Color(0xffffff));
        controls.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3)), BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        controls.setLayout(new BorderLayout(10, 0));
        controls.add(ports, BorderLayout.WEST);
        controls.add(actions, BorderLayout.EAST);

        ports.setOpaque(false);
        ports.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        ports.add(tcpLabel);
        ports.add(txtTcp);
        ports.add(wsLabel);
        ports.add(txtWs);

        tcpLabel.setText("TCP");
        tcpLabel.setForeground(new Color(0x132c4f));
        tcpLabel.setFont(new Font("Dialog", 1, 13));
        tcpLabel.setLabelFor(txtTcp);

        txtTcp.setText("5050");
        txtTcp.setColumns(6);
        txtTcp.setFont(new Font("Dialog", 0, 14));
        txtTcp.setForeground(new Color(0x132c4f));
        txtTcp.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3)), BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        wsLabel.setText("WebSocket");
        wsLabel.setForeground(new Color(0x132c4f));
        wsLabel.setFont(new Font("Dialog", 1, 13));
        wsLabel.setLabelFor(txtWs);

        txtWs.setText("5051");
        txtWs.setColumns(6);
        txtWs.setFont(new Font("Dialog", 0, 14));
        txtWs.setForeground(new Color(0x132c4f));
        txtWs.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3)), BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        actions.setOpaque(false);
        actions.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actions.add(btnStart);
        actions.add(btnStop);

        btnStart.setText("Khởi động");
        btnStart.setEnabled(true);
        btnStart.setBackground(new Color(0x1a5bb5));
        btnStart.setForeground(new Color(0xffffff));
        btnStart.setFont(new Font("Dialog", 1, 13));
        btnStart.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        btnStop.setText("Dừng");
        btnStop.setEnabled(false);
        btnStop.setBackground(new Color(0xffffff));
        btnStop.setForeground(new Color(0x132c4f));
        btnStop.setFont(new Font("Dialog", 1, 13));
        btnStop.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        logPanel.setBackground(new Color(0xffffff));
        logPanel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3)), BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        logPanel.setLayout(new BorderLayout(0, 8));
        logPanel.add(logTitle, BorderLayout.NORTH);
        logPanel.add(logScrollPane, BorderLayout.CENTER);

        logTitle.setText("Nhật ký máy chủ");
        logTitle.setForeground(new Color(0x132c4f));
        logTitle.setFont(new Font("Dialog", 1, 16));

        logScrollPane.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        logScrollPane.setViewportView(txtLog);

        txtLog.setRows(13);
        txtLog.setEditable(false);
        txtLog.setLineWrap(true);
        txtLog.setWrapStyleWord(true);
        txtLog.setForeground(new Color(0x132c4f));
        txtLog.setBackground(new Color(0xffffff));
        txtLog.setFont(new Font("Monospaced", 0, 13));
        txtLog.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        setContentPane(rootPanel);
        setSize(780, 530);
    }
    //GEN-END:initComponents

    //GEN-BEGIN:variables
    private JPanel rootPanel;
    private JPanel header;
    private JLabel heading;
    private JLabel lblStatus;
    private JPanel controls;
    private JPanel ports;
    private JLabel tcpLabel;
    private JTextField txtTcp;
    private JLabel wsLabel;
    private JTextField txtWs;
    private JPanel actions;
    private JButton btnStart;
    private JButton btnStop;
    private JPanel logPanel;
    private JLabel logTitle;
    private JScrollPane logScrollPane;
    private JTextArea txtLog;
    //GEN-END:variables
}

