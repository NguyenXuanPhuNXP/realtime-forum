package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmLogin extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel;
    private JPanel authCard;
    private JLabel headingLabel;
    private JPanel fieldsPanel;
    private JPanel usernameRow;
    private JLabel usernameRowLabel;
    private JTextField usernameField;
    private JPanel passwordRow;
    private JLabel passwordRowLabel;
    private JPasswordField passwordField;
    private JPanel endpointRow;
    private JPanel hostRow;
    private JLabel hostRowLabel;
    private JTextField hostField;
    private JPanel portRow;
    private JLabel portRowLabel;
    private JTextField portField;
    private JPanel footer;
    private JScrollPane feedbackScroll;
    private JTextArea statusLabel;
    private JPanel actions;
    private JButton loginButton;
    private JPanel secondaryActions;
    private JButton registerButton;
    private JButton guestButton;
    //GEN-END:variables
    public frmLogin() {
        initComponents();
        feedbackScroll.getViewport().setOpaque(false);
        statusLabel.getAccessibleContext().setAccessibleName("Thông báo đăng nhập");
        getRootPane().setDefaultButton(loginButton);
        loginButton.addActionListener(e -> login());
        guestButton.addActionListener(e -> openGuest());
        registerButton.addActionListener(e -> openRegistration());
        setLocationRelativeTo(null);
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        rootPanel = new JPanel();
        authCard = new JPanel();
        headingLabel = new JLabel();
        fieldsPanel = new JPanel();
        usernameRow = new JPanel();
        usernameRowLabel = new JLabel();
        usernameField = new JTextField();
        passwordRow = new JPanel();
        passwordRowLabel = new JLabel();
        passwordField = new JPasswordField();
        endpointRow = new JPanel();
        hostRow = new JPanel();
        hostRowLabel = new JLabel();
        hostField = new JTextField();
        portRow = new JPanel();
        portRowLabel = new JLabel();
        portField = new JTextField();
        footer = new JPanel();
        feedbackScroll = new JScrollPane();
        statusLabel = new JTextArea();
        actions = new JPanel();
        loginButton = new JButton();
        secondaryActions = new JPanel();
        registerButton = new JButton();
        guestButton = new JButton();

        setTitle("Realtime Forum | Đăng nhập");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setResizable(false);

        guestButton.setText("Xem với tư cách khách");
        guestButton.setBackground(new Color(0xffffff));
        guestButton.setForeground(new Color(0x132c4f));
        guestButton.setFont(new Font("Dialog", Font.BOLD, 13));
        guestButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        registerButton.setText("Đăng ký");
        registerButton.setBackground(new Color(0xffffff));
        registerButton.setForeground(new Color(0x132c4f));
        registerButton.setFont(new Font("Dialog", Font.BOLD, 13));
        registerButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        secondaryActions.setOpaque(false);
        secondaryActions.setLayout(new GridLayout(1, 2, 8, 0));
        secondaryActions.add(registerButton);
        secondaryActions.add(guestButton);

        loginButton.setText("Đăng nhập");
        loginButton.setBackground(new Color(0x1a5bb5));
        loginButton.setForeground(new Color(0xffffff));
        loginButton.setFont(new Font("Dialog", Font.BOLD, 13));
        loginButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x1a5bb5), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        actions.setOpaque(false);
        actions.setLayout(new BorderLayout(0, 8));
        actions.add(loginButton, BorderLayout.NORTH);
        actions.add(secondaryActions, BorderLayout.CENTER);

        statusLabel.setRows(2);
        statusLabel.setColumns(32);
        statusLabel.setLineWrap(true);
        statusLabel.setWrapStyleWord(true);
        statusLabel.setOpaque(true);
        statusLabel.setBackground(Color.WHITE);
        statusLabel.setEditable(false);
        statusLabel.setFocusable(false);
        statusLabel.setFont(new Font("Dialog", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(0x425d7e));

        feedbackScroll.setOpaque(false);
        feedbackScroll.setBackground(Color.WHITE);
        feedbackScroll.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        feedbackScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        feedbackScroll.setViewportView(statusLabel);

        footer.setOpaque(false);
        footer.setLayout(new BorderLayout(0, 10));
        footer.add(feedbackScroll, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);

        portField.setColumns(6);
        portField.setFont(new Font("Dialog", Font.PLAIN, 14));
        portField.setForeground(new Color(0x132c4f));
        portField.setBackground(new Color(0xffffff));
        portField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        portField.setText("5050");

        portRowLabel.setText("Cổng TCP");
        portRowLabel.setForeground(new Color(0x132c4f));
        portRowLabel.setFont(new Font("Dialog", Font.PLAIN, 13));
        portRowLabel.setLabelFor(portField);

        portRow.setOpaque(false);
        portRow.setLayout(new BorderLayout(0, 6));
        portRow.add(portRowLabel, BorderLayout.NORTH);
        portRow.add(portField, BorderLayout.CENTER);

        hostField.setColumns(18);
        hostField.setFont(new Font("Dialog", Font.PLAIN, 14));
        hostField.setForeground(new Color(0x132c4f));
        hostField.setBackground(new Color(0xffffff));
        hostField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(9, 11, 9, 11)));
        hostField.setText("127.0.0.1");

        hostRowLabel.setText("Địa chỉ server");
        hostRowLabel.setForeground(new Color(0x132c4f));
        hostRowLabel.setFont(new Font("Dialog", Font.PLAIN, 13));
        hostRowLabel.setLabelFor(hostField);

        hostRow.setOpaque(false);
        hostRow.setLayout(new BorderLayout(0, 6));
        hostRow.add(hostRowLabel, BorderLayout.NORTH);
        hostRow.add(hostField, BorderLayout.CENTER);

        endpointRow.setOpaque(false);
        endpointRow.setLayout(new BorderLayout(10, 0));
        endpointRow.add(hostRow, BorderLayout.CENTER);
        endpointRow.add(portRow, BorderLayout.EAST);

        passwordField.setColumns(24);
        passwordField.setFont(new Font("Dialog", Font.PLAIN, 14));
        passwordField.setForeground(new Color(0x132c4f));
        passwordField.setBackground(new Color(0xffffff));
        passwordField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(9, 11, 9, 11)));

        passwordRowLabel.setText("Mật khẩu");
        passwordRowLabel.setForeground(new Color(0x132c4f));
        passwordRowLabel.setFont(new Font("Dialog", Font.PLAIN, 13));
        passwordRowLabel.setLabelFor(passwordField);

        passwordRow.setOpaque(false);
        passwordRow.setLayout(new BorderLayout(0, 6));
        passwordRow.add(passwordRowLabel, BorderLayout.NORTH);
        passwordRow.add(passwordField, BorderLayout.CENTER);

        usernameField.setColumns(24);
        usernameField.setFont(new Font("Dialog", Font.PLAIN, 14));
        usernameField.setForeground(new Color(0x132c4f));
        usernameField.setBackground(new Color(0xffffff));
        usernameField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(9, 11, 9, 11)));

        usernameRowLabel.setText("Tên tài khoản");
        usernameRowLabel.setForeground(new Color(0x132c4f));
        usernameRowLabel.setFont(new Font("Dialog", Font.PLAIN, 13));
        usernameRowLabel.setLabelFor(usernameField);

        usernameRow.setOpaque(false);
        usernameRow.setLayout(new BorderLayout(0, 6));
        usernameRow.add(usernameRowLabel, BorderLayout.NORTH);
        usernameRow.add(usernameField, BorderLayout.CENTER);

        fieldsPanel.setOpaque(false);
        fieldsPanel.setLayout(new GridLayout(3, 1, 0, 12));
        fieldsPanel.add(usernameRow);
        fieldsPanel.add(passwordRow);
        fieldsPanel.add(endpointRow);

        headingLabel.setText("Đăng nhập");
        headingLabel.setForeground(new Color(0x132c4f));
        headingLabel.setFont(new Font("Dialog", Font.BOLD, 24));

        authCard.setBackground(new Color(0xffffff));
        authCard.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(20, 22, 16, 22)));
        authCard.setLayout(new BorderLayout(0, 16));
        authCard.add(headingLabel, BorderLayout.NORTH);
        authCard.add(fieldsPanel, BorderLayout.CENTER);
        authCard.add(footer, BorderLayout.SOUTH);

        rootPanel.setBackground(new Color(0xf1f7ff));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        rootPanel.setLayout(new BorderLayout(0, 0));
        rootPanel.add(authCard, BorderLayout.NORTH);

        getContentPane().add(rootPanel, BorderLayout.CENTER);
        pack();
    }
    //GEN-END:initComponents

    private String serverHost() {
        String host = hostField.getText().trim();
        if (host.isEmpty()) throw new IllegalArgumentException("Hãy nhập địa chỉ máy chủ.");
        return host;
    }

    private int serverPort() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Cổng TCP phải nằm trong khoảng 1–65535.");
        }
    }

    private void openGuest() {
        try {
            new frmClient(serverHost(), serverPort(), null, "Khách").setVisible(true);
            dispose();
        } catch (Exception e) {
            ForumTheme.feedback(statusLabel, ForumTheme.requestError(e, "Không thể mở bảng tin."), true);
        }
    }

    private void openRegistration() {
        try {
            new frmRegister(serverHost(), Integer.toString(serverPort()), this).setVisible(true);
            setVisible(false);
        } catch (IllegalArgumentException e) {
            ForumTheme.feedback(statusLabel, e.getMessage(), true);
        }
    }

    private void login() {
        if (!loginButton.isEnabled()) return;
        final String host;
        final int port;
        try {
            host = serverHost();
            port = serverPort();
        } catch (IllegalArgumentException e) {
            ForumTheme.feedback(statusLabel, e.getMessage(), true);
            return;
        }
        String user = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (user.isBlank() || password.isBlank()) {
            ForumTheme.feedback(statusLabel, "Hãy nhập tên tài khoản và mật khẩu.", true);
            return;
        }
        setBusy(true);
        ForumTheme.feedback(statusLabel, "Đang đăng nhập…", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                try (TcpClient client = new TcpClient(host, port)) {
                    return client.call("LOGIN", null, Map.of("username", user, "password", password));
                }
            }

            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    Map<?, ?> data = (Map<?, ?>) response.data;
                    String token = String.valueOf(data.get("token"));
                    boolean admin = ((Number) data.get("role")).intValue() == 2;
                    JFrame destination = admin ? new frmAdmin(host, port, token, user)
                            : new frmClient(host, port, token, user);
                    destination.setVisible(true);
                    dispose();
                } catch (Exception e) {
                    ForumTheme.feedback(statusLabel, ForumTheme.requestError(e, "Không thể đăng nhập."), true);
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        guestButton.setEnabled(!busy);
        registerButton.setEnabled(!busy);
    }
}
