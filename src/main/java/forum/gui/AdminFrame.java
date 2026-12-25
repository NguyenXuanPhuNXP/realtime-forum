package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class AdminFrame extends JFrame {
    private final String host,token; private final int port; //GEN-BEGIN:variables
    private JPanel rootPanel;
    //GEN-END:variables
    private JLabel status;
    private JTextArea usersText,postsText,commentsText; private JTextField userId,postId,commentId;
    public AdminFrame(String host,int port,String token){this.host=host;this.port=port;this.token=token;initComponents();setLocationRelativeTo(null);refresh("ADMIN_LIST_USERS");}
    //GEN-BEGIN:initComponents
    private void initComponents(){setTitle("Realtime Forum | Quản trị");setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);rootPanel=new JPanel(new BorderLayout(16,16));rootPanel.setBorder(new EmptyBorder(20,24,20,24));rootPanel.setBackground(ForumTheme.CANVAS);JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);JLabel title=ForumTheme.heading("Trung tâm quản trị",24f);JPanel nav=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));nav.setOpaque(false);JButton forum=ForumTheme.softButton("Mở bảng tin"),logout=ForumTheme.softButton("Đăng xuất");nav.add(forum);nav.add(logout);header.add(title,BorderLayout.WEST);header.add(nav,BorderLayout.EAST);rootPanel.add(header,BorderLayout.NORTH);JTabbedPane tabs=new JTabbedPane();tabs.setFont(tabs.getFont().deriveFont(Font.BOLD,13f));tabs.setBackground(ForumTheme.SURFACE);tabs.setForeground(ForumTheme.INK);usersText=area();postsText=area();commentsText=area();tabs.addTab("Tài khoản",managementPanel("ADMIN_LIST_USERS",usersText,"ID tài khoản","Đổi trạng thái", "ADMIN_TOGGLE_USER"));tabs.addTab("Bài viết",managementPanel("ADMIN_LIST_POSTS",postsText,"ID bài viết","Xóa mềm bài", "DELETE_POST"));tabs.addTab("Bình luận",managementPanel("ADMIN_LIST_COMMENTS",commentsText,"ID bình luận","Xóa mềm bình luận", "DELETE_COMMENT"));rootPanel.add(tabs,BorderLayout.CENTER);status=new JLabel("Quyền quản trị được xác minh ở server.");status.setForeground(ForumTheme.MUTED);status.setBorder(new EmptyBorder(5,3,0,3));rootPanel.add(status,BorderLayout.SOUTH);setContentPane(rootPanel);setMinimumSize(new Dimension(700,540));setSize(980,680);forum.addActionListener(e->new ClientFrame(host,port,token,"Quản trị viên").setVisible(true));logout.addActionListener(e->{new LoginFrame().setVisible(true);dispose();});}
    //GEN-END:initComponents
    private JTextArea area(){JTextArea a=new JTextArea();a.setEditable(false);a.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,13));a.setForeground(ForumTheme.INK);a.setBackground(Color.WHITE);a.setBorder(new EmptyBorder(12,14,12,14));a.setLineWrap(true);a.setWrapStyleWord(true);return a;}
    private JPanel managementPanel(String loadCommand,JTextArea output,String idLabel,String actionLabel,String actionCommand){JPanel p=new JPanel(new BorderLayout(12,12));p.setBackground(Color.WHITE);p.setBorder(new EmptyBorder(14,14,14,14));JScrollPane scroll=new JScrollPane(output);scroll.setBorder(BorderFactory.createLineBorder(ForumTheme.LINE));p.add(scroll,BorderLayout.CENTER);JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT,8,4));controls.setBackground(Color.WHITE);JButton refresh=ForumTheme.softButton("Tải danh sách"),action=actionCommand.equals("ADMIN_TOGGLE_USER")?ForumTheme.primaryButton(actionLabel):ForumTheme.softButton(actionLabel);JTextField idField=new JTextField(8);ForumTheme.styleField(idField);if(actionCommand.equals("ADMIN_TOGGLE_USER"))userId=idField;else if(actionCommand.equals("DELETE_POST"))postId=idField;else commentId=idField;controls.add(refresh);controls.add(new JLabel(idLabel));controls.add(idField);controls.add(action);p.add(controls,BorderLayout.SOUTH);refresh.addActionListener(e->refresh(loadCommand));action.addActionListener(e->{try{long id=Long.parseLong(idField.getText().trim());String key=actionCommand.equals("ADMIN_TOGGLE_USER")?"userId":"id";if(actionCommand.startsWith("DELETE_")){if(JOptionPane.showConfirmDialog(this,"Xác nhận xóa mềm mục đã chọn?","Xác nhận",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;}run(actionCommand,Map.of(key,id),()->refresh(loadCommand));}catch(NumberFormatException ex){status.setText("Hãy nhập ID hợp lệ.");}});return p;}
    private void refresh(String cmd){status.setText("Đang tải dữ liệu quản trị...");new SwingWorker<Response,Void>(){protected Response doInBackground()throws Exception{return call(cmd,Map.of());}protected void done(){try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);String text=r.data==null?"":r.data.toString();if(cmd.equals("ADMIN_LIST_USERS"))usersText.setText(text);else if(cmd.equals("ADMIN_LIST_POSTS"))postsText.setText(text);else commentsText.setText(text);status.setText("Đã cập nhật danh sách.");}catch(Exception ex){status.setText(message(ex));}}}.execute();}
    private void run(String cmd,Map<String,Object> data,Runnable after){new SwingWorker<Response,Void>(){protected Response doInBackground()throws Exception{return call(cmd,data);}protected void done(){try{Response r=get();if(!r.ok)throw new IllegalArgumentException(r.message);status.setText(r.message);after.run();}catch(Exception ex){status.setText(message(ex));}}}.execute();}
    private Response call(String cmd,Map<String,Object> data)throws Exception{try(TcpClient c=new TcpClient(host,port)){return c.call(cmd,token,data);}}
    private String message(Exception e){Throwable t=e.getCause()==null?e:e.getCause();return t.getMessage()==null?"Lỗi kết nối server.":t.getMessage();}
}




