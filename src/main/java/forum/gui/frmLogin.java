package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmLogin extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel, cardPreview, previewHeader, previewFields, previewFooter, previewActions;
    private JLabel previewTitle, serverLabelPreview, portLabelPreview, usernameLabelPreview, passwordLabelPreview;
    private JTextArea previewStatus;
    private JTextField previewHost, previewPort, previewUsername;
    private JPasswordField previewPassword;
    private JButton previewLogin, previewRegister, previewGuest;
    //GEN-END:variables
    private JTextField hostField, portField, usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JTextArea statusLabel;

    public frmLogin() {
        initComponents();
        styleForm();
        setLocationRelativeTo(null);
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Đăng nhập");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel(new BorderLayout());
        cardPreview = new JPanel(new BorderLayout(0, 16));
        previewHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        previewTitle = new JLabel("Đăng nhập");
        previewHeader.add(previewTitle);
        previewFields = new JPanel(new GridLayout(4, 2, 8, 8));
        previewHost = new JTextField("127.0.0.1");
        previewPort = new JTextField("5050");
        previewUsername = new JTextField();
        previewPassword = new JPasswordField();
        serverLabelPreview = new JLabel("Địa chỉ server");
        portLabelPreview = new JLabel("Cổng TCP");
        usernameLabelPreview = new JLabel("Tên tài khoản");
        passwordLabelPreview = new JLabel("Mật khẩu");
        previewFields.add(serverLabelPreview);
        previewFields.add(previewHost);
        previewFields.add(portLabelPreview);
        previewFields.add(previewPort);
        previewFields.add(usernameLabelPreview);
        previewFields.add(previewUsername);
        previewFields.add(passwordLabelPreview);
        previewFields.add(previewPassword);
        previewActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        previewLogin = new JButton("Đăng nhập");
        previewRegister = new JButton("Đăng ký");
        previewGuest = new JButton("Xem với tư cách khách");
        previewStatus = new JTextArea();
        previewActions.add(previewRegister);
        previewActions.add(previewGuest);
        previewActions.add(previewLogin);
        previewFooter = new JPanel(new BorderLayout(0, 10));
        previewFooter.add(previewStatus, BorderLayout.CENTER);
        previewFooter.add(previewActions, BorderLayout.SOUTH);
        cardPreview.add(previewHeader, BorderLayout.NORTH);
        cardPreview.add(previewFields, BorderLayout.CENTER);
        cardPreview.add(previewFooter, BorderLayout.SOUTH);
        rootPanel.add(cardPreview, BorderLayout.CENTER);
        hostField = previewHost;
        portField = previewPort;
        usernameField = previewUsername;
        passwordField = previewPassword;
        loginButton = previewLogin;
        statusLabel = previewStatus;
        setContentPane(rootPanel);
        loginButton.addActionListener(e -> login());
        previewGuest.addActionListener(e -> openGuest());
        previewRegister.addActionListener(e -> openRegistration());
    }
    //GEN-END:initComponents

    private void styleForm() {
        ForumTheme.styleAuthCard(rootPanel, cardPreview, previewTitle, previewStatus);
        previewHeader.setOpaque(false);
        previewFields.setOpaque(false);
        previewFooter.setOpaque(false);
        previewFooter.add(ForumTheme.feedbackScroll(previewStatus), BorderLayout.CENTER);
        previewActions.setOpaque(false);
        previewFields.removeAll();
        previewFields.setLayout(new GridLayout(3, 1, 0, 12));
        previewFields.add(ForumTheme.fieldRow(usernameLabelPreview, previewUsername, 24));
        previewFields.add(ForumTheme.fieldRow(passwordLabelPreview, previewPassword, 24));
        JPanel endpoint = new JPanel(new BorderLayout(10, 0));
        endpoint.setOpaque(false);
        endpoint.add(ForumTheme.fieldRow(serverLabelPreview, previewHost, 18), BorderLayout.CENTER);
        endpoint.add(ForumTheme.fieldRow(portLabelPreview, previewPort, 6), BorderLayout.EAST);
        previewFields.add(endpoint);

        ForumTheme.styleSoftButton(previewRegister);
        ForumTheme.styleSoftButton(previewGuest);
        ForumTheme.stylePrimaryButton(previewLogin);
        previewActions.remove(previewLogin);
        previewActions.setLayout(new GridLayout(1, 2, 8, 0));
        JPanel buttons = new JPanel(new BorderLayout(0, 8));
        buttons.setOpaque(false);
        buttons.add(previewLogin, BorderLayout.NORTH);
        buttons.add(previewActions, BorderLayout.CENTER);
        previewFooter.add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(previewLogin);
        setResizable(false);
        pack();
    }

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
                    JFrame destination = admin ? new frmAdmin(host, port, token)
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
        previewGuest.setEnabled(!busy);
        previewRegister.setEnabled(!busy);
    }
}
