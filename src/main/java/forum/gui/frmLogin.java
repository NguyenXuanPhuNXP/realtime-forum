package forum.gui;

import com.google.gson.Gson;
import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class frmLogin extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel, cardPreview, previewHeader, previewFields, previewFooter, previewActions;
    private JLabel previewBrand, previewTitle, previewSubtitle, previewStatus, serverLabelPreview, portLabelPreview, usernameLabelPreview, passwordLabelPreview;
    private JTextField previewHost, previewPort, previewUsername;
    private JPasswordField previewPassword;
    private JButton previewLogin, previewRegister, previewGuest;
    //GEN-END:variables
    private JTextField hostField, portField, usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel statusLabel;

    public frmLogin() {
        initComponents();
        setLocationRelativeTo(null);
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Đăng nhập");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel(new BorderLayout());
        cardPreview = new JPanel(new BorderLayout(8, 10));
        previewHeader = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        previewBrand = new JLabel("Realtime Forum");
        previewTitle = new JLabel("Chào mừng trở lại");
        previewSubtitle = new JLabel("Đăng nhập để tham gia thảo luận.");
        previewHeader.add(previewBrand);
        previewHeader.add(previewTitle);
        previewHeader.add(previewSubtitle);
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
        previewActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        previewLogin = new JButton("Đăng nhập");
        previewRegister = new JButton("Tạo tài khoản mới");
        previewGuest = new JButton("Xem với tư cách khách");
        previewStatus = new JLabel("Trạng thái đăng nhập");
        previewActions.add(previewLogin);
        previewActions.add(previewRegister);
        previewActions.add(previewGuest);
        previewFooter = new JPanel(new BorderLayout());
        previewFooter.add(previewActions, BorderLayout.CENTER);
        previewFooter.add(previewStatus, BorderLayout.SOUTH);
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
        setSize(500, 660);
        setMinimumSize(new Dimension(500, 660));
        loginButton.addActionListener(e -> login());
        previewGuest.addActionListener(e -> openGuest());
        passwordField.addActionListener(e -> login());
        previewRegister.addActionListener(e -> { new frmRegister(hostField.getText().trim(), portField.getText().trim(), this).setVisible(true); setVisible(false); });
    }
    //GEN-END:initComponents

    private void openGuest(){try{String host=hostField.getText().trim();int port=Integer.parseInt(portField.getText().trim());if(host.isBlank()||port<1||port>65535)throw new IllegalArgumentException("Địa chỉ server hoặc cổng không hợp lệ.");new frmClient(host,port,null,"Khách").setVisible(true);dispose();}catch(Exception ex){statusLabel.setText(ex.getMessage());}}

    private void login() {
        String host=hostField.getText().trim(), user=usernameField.getText().trim(), pass=new String(passwordField.getPassword());
        int port;
        try { port=Integer.parseInt(portField.getText().trim()); if(port<1||port>65535) throw new NumberFormatException(); }
        catch(NumberFormatException e){statusLabel.setText("Cổng phải nằm trong khoảng 1–65535.");return;}
        if(host.isBlank()||user.isBlank()||pass.isBlank()){statusLabel.setText("Hãy nhập địa chỉ server, tên tài khoản và mật khẩu.");return;}
        setBusy(true,"Đang xác thực...");
        final int tcpPort=port;
        new SwingWorker<Response,Void>() {
            protected Response doInBackground() throws Exception { try(TcpClient client=new TcpClient(host,tcpPort)){return client.call("LOGIN",null,Map.of("username",user,"password",pass));} }
            protected void done(){try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);Map<?,?> data=(Map<?,?>)r.data;String token=String.valueOf(data.get("token"));boolean admin=((Number)data.get("role")).intValue()==2;dispose();if(admin)new frmAdmin(host,tcpPort,token).setVisible(true);else new frmClient(host,tcpPort,token,user).setVisible(true);}catch(Exception ex){Throwable cause=ex.getCause()==null?ex:ex.getCause();setBusy(false,cause.getMessage()==null?"Không thể đăng nhập.":cause.getMessage());}}
        }.execute();
    }
    private void setBusy(boolean busy,String message){loginButton.setEnabled(!busy);statusLabel.setText(message);}
}






