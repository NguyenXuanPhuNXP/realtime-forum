package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.*;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class frmAdmin extends JFrame {
    private final String host, token;
    private final int port;
    //GEN-BEGIN:variables
    private JPanel rootPanel, previewHeader, previewNav, previewUsersPanel, previewPostsPanel, previewCommentsPanel;
    private JScrollPane usersScroll, postsScroll, commentsScroll;
    private JLabel usersActionsPreview, postsActionsPreview, commentsActionsPreview;
    private JLabel previewTitle, previewStatus;
    private JButton previewForum, previewLogout;
    private JTabbedPane previewTabs;
    private JTextArea previewUsers, previewPosts, previewComments;
    //GEN-END:variables
    private JLabel status;
    private JTextArea usersText, postsText, commentsText;
    private JTextField userId, postId, commentId;

    public frmAdmin(String host, int port, String token) {
        this.host = host; this.port = port; this.token = token;
        initComponents(); installRuntimePanels(); setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
        refresh("ADMIN_LIST_USERS");
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Quản trị");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel(new BorderLayout(12, 12));
        previewHeader = new JPanel(new BorderLayout(8, 8));
        previewTitle = new JLabel("Trung tâm quản trị");
        previewHeader.add(previewTitle, BorderLayout.WEST);
        previewNav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        previewForum = new JButton("Mở bảng tin"); previewForum.setEnabled(false);
        previewLogout = new JButton("Đăng xuất"); previewLogout.setEnabled(false);
        previewNav.add(previewForum); previewNav.add(previewLogout);
        previewHeader.add(previewNav, BorderLayout.EAST);
        rootPanel.add(previewHeader, BorderLayout.NORTH);
        previewTabs = new JTabbedPane();
        previewUsers = previewArea("Danh sách tài khoản · trạng thái · thao tác quản trị");
        previewPosts = previewArea("Danh sách bài viết · thao tác xóa mềm");
        previewComments = previewArea("Danh sách bình luận · thao tác xóa mềm");
        previewUsersPanel = previewTab(previewUsers, "Tài khoản · tải danh sách · đổi trạng thái", usersScroll = new JScrollPane(), usersActionsPreview = new JLabel());
        previewPostsPanel = previewTab(previewPosts, "Bài viết · tải danh sách · xóa mềm", postsScroll = new JScrollPane(), postsActionsPreview = new JLabel());
        previewCommentsPanel = previewTab(previewComments, "Bình luận · tải danh sách · xóa mềm", commentsScroll = new JScrollPane(), commentsActionsPreview = new JLabel());
        previewTabs.addTab("Tài khoản", previewUsersPanel);
        previewTabs.addTab("Bài viết", previewPostsPanel);
        previewTabs.addTab("Bình luận", previewCommentsPanel);
        rootPanel.add(previewTabs, BorderLayout.CENTER);
        previewStatus = new JLabel("Trạng thái thao tác quản trị");
        rootPanel.add(previewStatus, BorderLayout.SOUTH);
        setContentPane(rootPanel); setMinimumSize(new Dimension(700, 540)); setSize(980, 680);
    }
    //GEN-END:initComponents

    private JTextArea previewArea(String text) { JTextArea a = new JTextArea(text); a.setEditable(false); a.setLineWrap(true); a.setWrapStyleWord(true); return a; }
    private JPanel previewTab(JTextArea area, String actions, JScrollPane scroll, JLabel actionLabel) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        scroll.setViewportView(area); panel.add(scroll, BorderLayout.CENTER);
        actionLabel.setText("Tải danh sách   ·   " + actions); panel.add(actionLabel, BorderLayout.SOUTH);
        return panel;
    }
    private void installRuntimePanels() {
        rootPanel.removeAll(); rootPanel.setLayout(new BorderLayout(16, 16));
        rootPanel.setBorder(new EmptyBorder(20, 24, 20, 24)); rootPanel.setBackground(ForumTheme.CANVAS);
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        JLabel title = ForumTheme.heading("Trung tâm quản trị", 24f);
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); nav.setOpaque(false);
        JButton forum = ForumTheme.softButton("Mở bảng tin"), logout = ForumTheme.softButton("Đăng xuất");
        nav.add(forum); nav.add(logout); header.add(title, BorderLayout.WEST); header.add(nav, BorderLayout.EAST); rootPanel.add(header, BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane(); tabs.setFont(tabs.getFont().deriveFont(Font.BOLD, 13f));
        tabs.setBackground(ForumTheme.SURFACE); tabs.setForeground(ForumTheme.INK);
        usersText = area(); postsText = area(); commentsText = area();
        tabs.addTab("Tài khoản", managementPanel("ADMIN_LIST_USERS", usersText, "ID tài khoản", "Đổi trạng thái", "ADMIN_TOGGLE_USER"));
        tabs.addTab("Bài viết", managementPanel("ADMIN_LIST_POSTS", postsText, "ID bài viết", "Xóa mềm bài", "DELETE_POST"));
        tabs.addTab("Bình luận", managementPanel("ADMIN_LIST_COMMENTS", commentsText, "ID bình luận", "Xóa mềm bình luận", "DELETE_COMMENT"));
        rootPanel.add(tabs, BorderLayout.CENTER);
        status = new JLabel("Quyền quản trị được xác minh ở server."); status.setForeground(ForumTheme.MUTED);
        status.setBorder(new EmptyBorder(5, 3, 0, 3)); rootPanel.add(status, BorderLayout.SOUTH);
        setContentPane(rootPanel);
        forum.addActionListener(e -> new frmClient(host, port, token, "Quản trị viên").setVisible(true));
        logout.addActionListener(e -> { new frmLogin().setVisible(true); dispose(); });
    }

    private JTextArea area() { JTextArea a = new JTextArea(); a.setEditable(false); a.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13)); a.setForeground(ForumTheme.INK); a.setBackground(Color.WHITE); a.setBorder(new EmptyBorder(12, 14, 12, 14)); a.setLineWrap(true); a.setWrapStyleWord(true); return a; }
    private JPanel managementPanel(String loadCommand, JTextArea output, String idLabel, String actionLabel, String actionCommand) {
        JPanel p = new JPanel(new BorderLayout(12, 12)); p.setBackground(Color.WHITE); p.setBorder(new EmptyBorder(14, 14, 14, 14));
        JScrollPane scroll = new JScrollPane(output); scroll.setBorder(BorderFactory.createLineBorder(ForumTheme.LINE)); p.add(scroll, BorderLayout.CENTER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4)); controls.setBackground(Color.WHITE);
        JButton refresh = ForumTheme.softButton("Tải danh sách"), action = actionCommand.equals("ADMIN_TOGGLE_USER") ? ForumTheme.primaryButton(actionLabel) : ForumTheme.softButton(actionLabel);
        JTextField idField = new JTextField(8); ForumTheme.styleField(idField);
        if (actionCommand.equals("ADMIN_TOGGLE_USER")) userId = idField; else if (actionCommand.equals("DELETE_POST")) postId = idField; else commentId = idField;
        controls.add(refresh); controls.add(new JLabel(idLabel)); controls.add(idField); controls.add(action); p.add(controls, BorderLayout.SOUTH);
        refresh.addActionListener(e -> refresh(loadCommand));
        action.addActionListener(e -> { try { long id = Long.parseLong(idField.getText().trim()); String key = actionCommand.equals("ADMIN_TOGGLE_USER") ? "userId" : "id";
            if (actionCommand.startsWith("DELETE_") && JOptionPane.showConfirmDialog(this, "Xác nhận xóa mềm mục đã chọn?", "Xác nhận", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            run(actionCommand, Map.of(key, id), () -> refresh(loadCommand));
        } catch (NumberFormatException ex) { status.setText("Hãy nhập ID hợp lệ."); } });
        return p;
    }
    private void refresh(String cmd) { status.setText("Đang tải dữ liệu quản trị..."); new SwingWorker<Response, Void>() {
        protected Response doInBackground() throws Exception { return call(cmd, Map.of()); }
        protected void done() { try { Response r = get(); if (!r.ok) throw new IllegalArgumentException(r.message); String text = r.data == null ? "" : r.data.toString();
            if (cmd.equals("ADMIN_LIST_USERS")) usersText.setText(text); else if (cmd.equals("ADMIN_LIST_POSTS")) postsText.setText(text); else commentsText.setText(text); status.setText("Đã cập nhật danh sách.");
        } catch (Exception ex) { status.setText(message(ex)); } }
    }.execute(); }
    private void run(String cmd, Map<String, Object> data, Runnable after) { new SwingWorker<Response, Void>() {
        protected Response doInBackground() throws Exception { return call(cmd, data); }
        protected void done() { try { Response r = get(); if (!r.ok) throw new IllegalArgumentException(r.message); status.setText(r.message); after.run(); } catch (Exception ex) { status.setText(message(ex)); } }
    }.execute(); }
    private Response call(String cmd, Map<String, Object> data) throws Exception { try (TcpClient c = new TcpClient(host, port)) { return c.call(cmd, token, data); } }
    private String message(Exception e) { Throwable t = e.getCause() == null ? e : e.getCause(); return t.getMessage() == null ? "Lỗi kết nối server." : t.getMessage(); }
}


