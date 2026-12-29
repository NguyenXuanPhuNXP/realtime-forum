package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmRegister extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel, cardPreview, previewHeader, previewFields, previewFooter, previewActions;
    private JLabel previewTitle, usernameLabelPreview, passwordLabelPreview, confirmLabelPreview;
    private JTextArea previewStatus;
    private JTextField previewUsername;
    private JPasswordField previewPassword, previewConfirm;
    private JButton previewSubmit, previewBack;
    //GEN-END:variables
    private final frmLogin loginFrame;
    private final String host; private final int port;
    private JTextField usernameField; private JPasswordField passwordField, confirmField; private JTextArea status; private JButton submit;
    public frmRegister(String hostText,String portText,frmLogin owner){loginFrame=owner;host=hostText;int p;try{p=Integer.parseInt(portText);}catch(Exception e){p=5050;}port=p;initComponents();styleForm();setLocationRelativeTo(owner);}
    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Đăng ký");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        rootPanel = new JPanel(new BorderLayout());
        cardPreview = new JPanel(new BorderLayout(0, 16));
        previewHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        previewTitle = new JLabel("Đăng ký");
        previewHeader.add(previewTitle);
        previewFields = new JPanel(new GridLayout(3, 2, 8, 8));
        previewUsername = new JTextField();
        previewPassword = new JPasswordField();
        previewConfirm = new JPasswordField();
        usernameLabelPreview = new JLabel("Tên tài khoản");
        passwordLabelPreview = new JLabel("Mật khẩu");
        confirmLabelPreview = new JLabel("Nhập lại mật khẩu");
        previewFields.add(usernameLabelPreview);
        previewFields.add(previewUsername);
        previewFields.add(passwordLabelPreview);
        previewFields.add(previewPassword);
        previewFields.add(confirmLabelPreview);
        previewFields.add(previewConfirm);
        previewActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        previewSubmit = new JButton("Đăng ký");
        previewBack = new JButton("Quay lại đăng nhập");
        previewStatus = new JTextArea();
        previewActions.add(previewBack);
        previewActions.add(previewSubmit);
        previewFooter = new JPanel(new BorderLayout(0, 10));
        previewFooter.add(previewStatus, BorderLayout.CENTER);
        previewFooter.add(previewActions, BorderLayout.SOUTH);
        cardPreview.add(previewHeader, BorderLayout.NORTH);
        cardPreview.add(previewFields, BorderLayout.CENTER);
        cardPreview.add(previewFooter, BorderLayout.SOUTH);
        rootPanel.add(cardPreview, BorderLayout.CENTER);
        usernameField = previewUsername;
        passwordField = previewPassword;
        confirmField = previewConfirm;
        submit = previewSubmit;
        status = previewStatus;
        setContentPane(rootPanel);
        submit.addActionListener(e -> register());
        previewBack.addActionListener(e -> close());
        addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { close(); } });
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
        previewFields.add(ForumTheme.fieldRow(confirmLabelPreview, previewConfirm, 24));

        ForumTheme.styleSoftButton(previewBack);
        ForumTheme.stylePrimaryButton(previewSubmit);
        previewActions.setLayout(new GridLayout(2, 1, 0, 8));
        previewActions.removeAll();
        previewActions.add(previewSubmit);
        previewActions.add(previewBack);
        getRootPane().setDefaultButton(previewSubmit);
        setResizable(false);
        pack();
    }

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
