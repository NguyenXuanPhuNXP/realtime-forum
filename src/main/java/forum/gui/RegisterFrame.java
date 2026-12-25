package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;

public class RegisterFrame extends JFrame {
    //GEN-BEGIN:variables
    private JPanel rootPanel;
    //GEN-END:variables
    private final LoginFrame loginFrame;
    private final String host; private final int port;
    private JTextField usernameField; private JPasswordField passwordField, confirmField; private JLabel status; private JButton submit;
    public RegisterFrame(String hostText,String portText,LoginFrame owner){loginFrame=owner;host=hostText;int p;try{p=Integer.parseInt(portText);}catch(Exception e){p=5050;}port=p;initComponents();setLocationRelativeTo(owner);}
    //GEN-BEGIN:initComponents
    private void initComponents(){setTitle("Realtime Forum | Đăng ký");setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);rootPanel=new JPanel(new GridBagLayout());rootPanel.setBackground(ForumTheme.CANVAS);rootPanel.setBorder(BorderFactory.createEmptyBorder(28,32,28,32));JPanel card=ForumTheme.card();card.setLayout(new GridBagLayout());card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(ForumTheme.LINE),BorderFactory.createEmptyBorder(26,30,26,30)));GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(8,6,8,6);c.fill=GridBagConstraints.HORIZONTAL;c.gridx=0;c.gridy=0;c.gridwidth=2;JLabel brand=ForumTheme.heading("Realtime Forum",14f);card.add(brand,c);c.gridy++;JLabel title=ForumTheme.heading("Tạo tài khoản",24f);card.add(title,c);c.gridy++;JLabel hint=ForumTheme.muted("Tài khoản mới mặc định là người dùng.");card.add(hint,c);usernameField=new JTextField(20);passwordField=new JPasswordField(20);confirmField=new JPasswordField(20);for(JComponent field:new JComponent[]{usernameField,passwordField,confirmField})ForumTheme.styleField(field);row(card,c,3,"Tên tài khoản",usernameField);row(card,c,4,"Mật khẩu",passwordField);row(card,c,5,"Nhập lại mật khẩu",confirmField);submit=ForumTheme.primaryButton("Đăng ký");c.gridx=0;c.gridy=6;c.gridwidth=2;card.add(submit,c);JButton back=ForumTheme.softButton("Quay lại đăng nhập");c.gridy=7;card.add(back,c);status=new JLabel(" ");status.setForeground(new Color(180,55,55));status.getAccessibleContext().setAccessibleName("Trạng thái đăng ký");c.gridy=8;card.add(status,c);rootPanel.add(card);setContentPane(rootPanel);pack();setMinimumSize(new Dimension(460,450));setSize(500,510);submit.addActionListener(e->register());back.addActionListener(e->close());addWindowListener(new java.awt.event.WindowAdapter(){@Override public void windowClosing(java.awt.event.WindowEvent e){close();}});}
    //GEN-END:initComponents
    private void row(JPanel p,GridBagConstraints c,int y,String label,JComponent field){c.gridwidth=1;c.gridx=0;c.gridy=y;p.add(new JLabel(label),c);c.gridx=1;p.add(field,c);}
    private void close(){loginFrame.setVisible(true);dispose();}
    private void register(){String u=usernameField.getText().trim(),p=new String(passwordField.getPassword()),confirm=new String(confirmField.getPassword());if(!u.matches("[A-Za-z0-9_]{3,32}")){status.setText("Tên tài khoản dùng 3–32 chữ, số hoặc dấu gạch dưới.");return;}if(p.length()<10||p.length()>128){status.setText("Mật khẩu cần từ 10 đến 128 ký tự.");return;}if(!p.equals(confirm)){status.setText("Hai mật khẩu chưa khớp.");return;}submit.setEnabled(false);status.setText("Đang tạo tài khoản...");new SwingWorker<Response,Void>(){protected Response doInBackground()throws Exception{try(TcpClient client=new TcpClient(host,port)){return client.call("REGISTER",null,Map.of("username",u,"password",p));}}protected void done(){submit.setEnabled(true);try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);JOptionPane.showMessageDialog(RegisterFrame.this,"Đăng ký thành công. Bạn có thể đăng nhập.");close();}catch(Exception ex){Throwable t=ex.getCause()==null?ex:ex.getCause();status.setText(t.getMessage()==null?"Không thể đăng ký.":t.getMessage());}}}.execute();}
}




