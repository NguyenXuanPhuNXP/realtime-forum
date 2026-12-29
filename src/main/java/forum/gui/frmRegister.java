package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmRegister extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel, cardPreview, previewHeader, previewFields, previewFooter, previewActions;
    private JLabel previewBrand, previewTitle, previewHint, previewStatus, usernameLabelPreview, passwordLabelPreview, confirmLabelPreview;
    private JTextField previewUsername;
    private JPasswordField previewPassword, previewConfirm;
    private JButton previewSubmit, previewBack;
    //GEN-END:variables
    private final frmLogin loginFrame;
    private final String host; private final int port;
    private JTextField usernameField; private JPasswordField passwordField, confirmField; private JLabel status; private JButton submit;
    public frmRegister(String hostText,String portText,frmLogin owner){loginFrame=owner;host=hostText;int p;try{p=Integer.parseInt(portText);}catch(Exception e){p=5050;}port=p;initComponents();setLocationRelativeTo(owner);}
    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Đăng ký");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        rootPanel = new JPanel(new BorderLayout());
        cardPreview = new JPanel(new BorderLayout(8, 10));
        previewHeader = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        previewBrand = new JLabel("Realtime Forum");
        previewTitle = new JLabel("Tạo tài khoản");
        previewHint = new JLabel("Tài khoản mới mặc định là người dùng.");
        previewHeader.add(previewBrand);
        previewHeader.add(previewTitle);
        previewHeader.add(previewHint);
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
        previewActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        previewSubmit = new JButton("Đăng ký");
        previewBack = new JButton("Quay lại đăng nhập");
        previewStatus = new JLabel("Trạng thái đăng ký");
        previewActions.add(previewSubmit);
        previewActions.add(previewBack);
        previewFooter = new JPanel(new BorderLayout());
        previewFooter.add(previewActions, BorderLayout.CENTER);
        previewFooter.add(previewStatus, BorderLayout.SOUTH);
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
        setSize(500, 560);
        setMinimumSize(new Dimension(500, 560));
        submit.addActionListener(e -> register());
        previewBack.addActionListener(e -> close());
        addWindowListener(new java.awt.event.WindowAdapter() { @Override public void windowClosing(java.awt.event.WindowEvent e) { close(); } });
    }
    //GEN-END:initComponents
    private void close(){loginFrame.setVisible(true);dispose();}
    private void register(){String u=usernameField.getText().trim(),p=new String(passwordField.getPassword()),confirm=new String(confirmField.getPassword());if(!u.matches("[A-Za-z0-9_]{3,32}")){status.setText("Tên tài khoản dùng 3–32 chữ, số hoặc dấu gạch dưới.");return;}if(p.length()<10||p.length()>128){status.setText("Mật khẩu cần từ 10 đến 128 ký tự.");return;}if(!p.equals(confirm)){status.setText("Hai mật khẩu chưa khớp.");return;}submit.setEnabled(false);status.setText("Đang tạo tài khoản...");new SwingWorker<Response,Void>(){protected Response doInBackground()throws Exception{try(TcpClient client=new TcpClient(host,port)){return client.call("REGISTER",null,Map.of("username",u,"password",p));}}protected void done(){submit.setEnabled(true);try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);JOptionPane.showMessageDialog(frmRegister.this,"Đăng ký thành công. Bạn có thể đăng nhập.");close();}catch(Exception ex){Throwable t=ex.getCause()==null?ex:ex.getCause();status.setText(t.getMessage()==null?"Không thể đăng ký.":t.getMessage());}}}.execute();}
}




