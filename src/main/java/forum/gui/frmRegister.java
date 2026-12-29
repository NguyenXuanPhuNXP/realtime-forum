package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmRegister extends JFrame {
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
    private JPanel confirmRow;
    private JLabel confirmRowLabel;
    private JPasswordField confirmField;
    private JPanel footer;
    private JScrollPane feedbackScroll;
    private JTextArea status;
    private JPanel actions;
    private JButton submit;
    private JButton backButton;
    //GEN-END:variables
    private final frmLogin loginFrame;
    private final String host;
    private final int port;

    public frmRegister(String hostText, String portText, frmLogin owner) {
        loginFrame = owner;
        host = hostText;
        int serverPort;
        try {
            serverPort = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            serverPort = 5050;
        }
        port = serverPort;
        initComponents();
        feedbackScroll.getViewport().setOpaque(false);
        status.getAccessibleContext().setAccessibleName("Thông báo đăng ký");
        getRootPane().setDefaultButton(submit);
        submit.addActionListener(e -> register());
        backButton.addActionListener(e -> close());
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { close(); }
        });
        setLocationRelativeTo(owner);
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
        confirmRow = new JPanel();
        confirmRowLabel = new JLabel();
        confirmField = new JPasswordField();
        footer = new JPanel();
        feedbackScroll = new JScrollPane();
        status = new JTextArea();
        actions = new JPanel();
        submit = new JButton();
        backButton = new JButton();

        setTitle("Realtime Forum | Đăng ký");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setResizable(false);

        backButton.setText("Quay lại đăng nhập");
        backButton.setBackground(new Color(0xffffff));
        backButton.setForeground(new Color(0x132c4f));
        backButton.setFont(new Font("Dialog", Font.BOLD, 13));
        backButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        submit.setText("Đăng ký");
        submit.setBackground(new Color(0x1a5bb5));
        submit.setForeground(new Color(0xffffff));
        submit.setFont(new Font("Dialog", Font.BOLD, 13));
        submit.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x1a5bb5), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        actions.setOpaque(false);
        actions.setLayout(new BorderLayout(0, 8));
        actions.add(submit, BorderLayout.NORTH);
        actions.add(backButton, BorderLayout.CENTER);

        status.setRows(2);
        status.setColumns(32);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setOpaque(true);
        status.setBackground(Color.WHITE);
        status.setEditable(false);
        status.setFocusable(false);
        status.setFont(new Font("Dialog", Font.PLAIN, 12));
        status.setForeground(new Color(0x425d7e));

        feedbackScroll.setOpaque(false);
        feedbackScroll.setBackground(Color.WHITE);
        feedbackScroll.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        feedbackScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        feedbackScroll.setViewportView(status);

        footer.setOpaque(false);
        footer.setLayout(new BorderLayout(0, 10));
        footer.add(feedbackScroll, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.SOUTH);

        confirmField.setColumns(24);
        confirmField.setFont(new Font("Dialog", Font.PLAIN, 14));
        confirmField.setForeground(new Color(0x132c4f));
        confirmField.setBackground(new Color(0xffffff));
        confirmField.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false), BorderFactory.createEmptyBorder(9, 11, 9, 11)));

        confirmRowLabel.setText("Nhập lại mật khẩu");
        confirmRowLabel.setForeground(new Color(0x132c4f));
        confirmRowLabel.setFont(new Font("Dialog", Font.PLAIN, 13));
        confirmRowLabel.setLabelFor(confirmField);

        confirmRow.setOpaque(false);
        confirmRow.setLayout(new BorderLayout(0, 6));
        confirmRow.add(confirmRowLabel, BorderLayout.NORTH);
        confirmRow.add(confirmField, BorderLayout.CENTER);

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
        fieldsPanel.add(confirmRow);

        headingLabel.setText("Đăng ký");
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

    private void close() {
        loginFrame.setVisible(true);
        dispose();
    }

    private void register() {
        if (!submit.isEnabled()) return;
        String user = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmation = new String(confirmField.getPassword());
        if (!user.matches("[A-Za-z0-9_]{3,32}")) {
            ForumTheme.feedback(status, "Tên tài khoản dùng 3–32 chữ, số hoặc dấu gạch dưới.", true);
            return;
        }
        if (password.length() < 10 || password.length() > 128) {
            ForumTheme.feedback(status, "Mật khẩu cần từ 10 đến 128 ký tự.", true);
            return;
        }
        if (!password.equals(confirmation)) {
            ForumTheme.feedback(status, "Hai mật khẩu chưa khớp.", true);
            return;
        }

        submit.setEnabled(false);
        ForumTheme.feedback(status, "Đang tạo tài khoản…", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                try (TcpClient client = new TcpClient(host, port)) {
                    return client.call("REGISTER", null, Map.of("username", user, "password", password));
                }
            }

            @Override protected void done() {
                if (!isDisplayable()) return;
                submit.setEnabled(true);
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    JOptionPane.showMessageDialog(frmRegister.this, "Đăng ký thành công. Bạn có thể đăng nhập.");
                    close();
                } catch (Exception e) {
                    ForumTheme.feedback(status, ForumTheme.requestError(e, "Không thể đăng ký."), true);
                }
            }
        }.execute();
    }
}
