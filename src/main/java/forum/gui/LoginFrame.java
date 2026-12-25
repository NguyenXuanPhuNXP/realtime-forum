package forum.gui;

import com.google.gson.Gson;
import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginFrame extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel;
    //GEN-END:variables
    private JTextField hostField, portField, usernameField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JLabel statusLabel;

    public LoginFrame() {
        initComponents();
        setLocationRelativeTo(null);
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Đăng nhập");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel(new GridBagLayout());
        rootPanel.setBorder(BorderFactory.createEmptyBorder(28, 36, 28, 36));
        rootPanel.setBackground(ForumTheme.CANVAS);
        JPanel card = ForumTheme.card();
        card.setLayout(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ForumTheme.LINE), new EmptyBorder(28, 32, 28, 32)));
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(7, 6, 7, 6); c.fill = GridBagConstraints.HORIZONTAL;
        JLabel brand = ForumTheme.heading("Realtime Forum", 14f);
        JLabel title = ForumTheme.heading("Chào mừng trở lại", 25f);
        JLabel sub = ForumTheme.muted("Đăng nhập để tham gia các cuộc thảo luận.");
        hostField = new JTextField("127.0.0.1", 18); portField = new JTextField("5050", 6);
        usernameField = new JTextField(18); passwordField = new JPasswordField(18);
        for (JComponent field : new JComponent[]{hostField, portField, usernameField, passwordField}) ForumTheme.styleField(field);
        addRow(card,c,0,brand); addRow(card,c,1,title); addRow(card,c,2,sub);
        addPair(card,c,3,"Địa chỉ server",hostField); addPair(card,c,4,"Cổng TCP",portField);
        addPair(card,c,5,"Tên tài khoản",usernameField); addPair(card,c,6,"Mật khẩu",passwordField);
        loginButton = ForumTheme.primaryButton("Đăng nhập");
        c.gridx=0;c.gridy=7;c.gridwidth=2;card.add(loginButton,c);
        JButton register = ForumTheme.softButton("Tạo tài khoản mới"); c.gridy=8;card.add(register,c);
        JButton guest = ForumTheme.softButton("Xem với tư cách khách"); c.gridy=9;card.add(guest,c);
        statusLabel = new JLabel(" "); statusLabel.setForeground(new Color(180, 55, 55)); statusLabel.getAccessibleContext().setAccessibleName("Trạng thái đăng nhập"); c.gridy=10;card.add(statusLabel,c);
        rootPanel.add(card); setContentPane(rootPanel); pack(); setMinimumSize(new Dimension(460, 570)); setSize(500, 610);
        loginButton.addActionListener(e -> login());
        guest.addActionListener(e -> openGuest());
        passwordField.addActionListener(e -> login());
        register.addActionListener(e -> { new RegisterFrame(hostField.getText().trim(), portField.getText().trim(), this).setVisible(true); setVisible(false); });
    }
    //GEN-END:initComponents
    private void addRow(JPanel p,GridBagConstraints c,int y,Component x){c.gridx=0;c.gridy=y;c.gridwidth=2;p.add(x,c);}
    private void addPair(JPanel p,GridBagConstraints c,int y,String label,JComponent input){c.gridwidth=1;c.gridx=0;c.gridy=y;p.add(new JLabel(label),c);c.gridx=1;p.add(input,c);}

    private void openGuest(){try{String host=hostField.getText().trim();int port=Integer.parseInt(portField.getText().trim());if(host.isBlank()||port<1||port>65535)throw new IllegalArgumentException("Địa chỉ server hoặc cổng không hợp lệ.");new ClientFrame(host,port,null,"Khách").setVisible(true);dispose();}catch(Exception ex){statusLabel.setText(ex.getMessage());}}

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
            protected void done(){try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);Map<?,?> data=(Map<?,?>)r.data;String token=String.valueOf(data.get("token"));boolean admin=((Number)data.get("role")).intValue()==2;dispose();if(admin)new AdminFrame(host,tcpPort,token).setVisible(true);else new ClientFrame(host,tcpPort,token,user).setVisible(true);}catch(Exception ex){Throwable cause=ex.getCause()==null?ex:ex.getCause();setBusy(false,cause.getMessage()==null?"Không thể đăng nhập.":cause.getMessage());}}
        }.execute();
    }
    private void setBusy(boolean busy,String message){loginButton.setEnabled(!busy);statusLabel.setText(message);}
}






