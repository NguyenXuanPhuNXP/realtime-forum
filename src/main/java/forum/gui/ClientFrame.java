package forum.gui;

import com.google.gson.Gson;
import forum.model.Response;
import forum.network.TcpClient;
import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import org.glassfish.tyrus.client.ClientManager;

public class ClientFrame extends JFrame {
    private final String host, token, username;
    private final int port;
    private final boolean guest;
    //GEN-BEGIN:variables
    private JPanel rootPanel;
    //GEN-END:variables
    private JPanel contentPanel, leftSidebar, rightSidebar, feedPanel, centerColumn;
    private JScrollPane feedScroll;
    private JTextArea composer;
    private JLabel status, attachmentStatus;
    private String imageBase64, imageName;
    private Session ws;
    private final Gson gson = new Gson();
    private final List<Preview> imagePreviews = new ArrayList<>();

    public ClientFrame(String host, int port, String token, String username) {
        this.host = host;
        this.port = port;
        this.token = token;
        this.username = username;
        this.guest = token == null;
        initComponents();
        setLocationRelativeTo(null);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { fitPreviews(); }
        });
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { closeEvents(); }
        });
        connectEvents();
        refreshFeed();
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Bảng tin");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(620, 640));
        setSize(1380, 900);

        rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(ForumTheme.CANVAS);
        rootPanel.add(buildTopBar(), BorderLayout.NORTH);

        contentPanel = new JPanel(new BorderLayout(18, 0));
        contentPanel.setBackground(ForumTheme.CANVAS);
        contentPanel.setBorder(new EmptyBorder(22, 24, 22, 24));
        leftSidebar = buildLeftSidebar();
        rightSidebar = buildRightSidebar();
        centerColumn = buildCenterColumn();
        contentPanel.add(centerColumn, BorderLayout.CENTER);
        rootPanel.add(contentPanel, BorderLayout.CENTER);
        setContentPane(rootPanel);

        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { applyResponsiveColumns(); }
        });
        applyResponsiveColumns();
    }
    //GEN-END:initComponents

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(18, 0));
        bar.setBackground(ForumTheme.SURFACE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ForumTheme.LINE),
                new EmptyBorder(12, 26, 12, 26)));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        JLabel mark = new JLabel("N");
        mark.setOpaque(true);
        mark.setBackground(ForumTheme.ACCENT);
        mark.setForeground(Color.WHITE);
        mark.setFont(mark.getFont().deriveFont(Font.BOLD, 18f));
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        mark.setPreferredSize(new Dimension(34, 34));
        brand.add(mark);
        JLabel name = ForumTheme.heading("Realtime Forum", 18f);
        brand.add(name);
        bar.add(brand, BorderLayout.WEST);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        account.setOpaque(false);
        account.add(ForumTheme.avatar(username, 36));
        JLabel accountName = new JLabel(guest ? "Khách" : username);
        accountName.setForeground(ForumTheme.INK);
        accountName.setFont(accountName.getFont().deriveFont(Font.BOLD, 13f));
        account.add(accountName);
        JButton accountMenu = ForumTheme.softButton("Tài khoản");
        accountMenu.getAccessibleContext().setAccessibleName("Mở menu tài khoản");
        JPopupMenu popup = new JPopupMenu();
        JMenuItem session = new JMenuItem(guest ? "Đăng nhập" : "Đăng xuất");
        session.addActionListener(e -> openLogin());
        popup.add(session);
        accountMenu.addActionListener(e -> popup.show(accountMenu, 0, accountMenu.getHeight()));
        account.add(accountMenu);
        bar.add(account, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildLeftSidebar() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JPanel nav = ForumTheme.card();
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.add(ForumTheme.heading("Điều hướng", 15f));
        nav.add(Box.createVerticalStrut(12));
        JButton feed = ForumTheme.primaryButton("Bảng tin");
        feed.setAlignmentX(Component.LEFT_ALIGNMENT);
        feed.addActionListener(e -> feedScroll.getVerticalScrollBar().setValue(0));
        nav.add(feed);
        nav.add(Box.createVerticalStrut(7));
        JButton compose = ForumTheme.softButton("Soạn bài");
        compose.setAlignmentX(Component.LEFT_ALIGNMENT);
        compose.setEnabled(!guest);
        compose.setToolTipText(guest ? "Đăng nhập để đăng bài" : "Chuyển tới khung soạn bài");
        compose.addActionListener(e -> composer.requestFocusInWindow());
        nav.add(compose);
        nav.add(Box.createVerticalStrut(14));
        nav.add(new javax.swing.JSeparator());
        nav.add(Box.createVerticalStrut(12));
        nav.add(ForumTheme.heading("Về diễn đàn", 14f));
        nav.add(Box.createVerticalStrut(7));
        JLabel about = wrappedNote("Một không gian nhỏ để chia sẻ bài viết, trao đổi ý kiến và đánh giá nội dung.", 180);
        about.setAlignmentX(Component.LEFT_ALIGNMENT);
        about.setFont(about.getFont().deriveFont(12f));
        nav.add(about);
        column.add(nav);
        column.add(Box.createVerticalStrut(14));
        JLabel foot = ForumTheme.muted("Kết nối trực tiếp với máy chủ diễn đàn.");
        foot.setBorder(new EmptyBorder(0, 5, 0, 5));
        foot.setFont(foot.getFont().deriveFont(11f));
        column.add(foot);
        column.setPreferredSize(new Dimension(232, 100));
        return column;
    }

    private JPanel buildRightSidebar() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JPanel activity = ForumTheme.card();
        activity.setLayout(new BoxLayout(activity, BoxLayout.Y_AXIS));
        activity.add(ForumTheme.heading("Realtime Forum", 17f));
        activity.add(Box.createVerticalStrut(9));
        activity.add(wrappedNote("Các thay đổi được gửi tới những người đang kết nối khi server hoạt động.", 220));
        activity.add(Box.createVerticalStrut(13));
        activity.add(infoLine("Bài viết", "Chia sẻ nội dung và ảnh đính kèm"));
        activity.add(Box.createVerticalStrut(9));
        activity.add(infoLine("Bình luận", "Trao đổi theo luồng, có trả lời"));
        activity.add(Box.createVerticalStrut(9));
        activity.add(infoLine("Đánh giá", "Chấm điểm từ 1 đến 5 sao"));
        column.add(activity);
        column.add(Box.createVerticalStrut(14));
        JPanel topics = ForumTheme.card();
        topics.setLayout(new BoxLayout(topics, BoxLayout.Y_AXIS));
        topics.add(ForumTheme.heading("Công nghệ diễn đàn", 15f));
        topics.add(Box.createVerticalStrut(10));
        topics.add(topicChip("Java 17"));
        topics.add(Box.createVerticalStrut(7));
        topics.add(topicChip("Swing · NetBeans"));
        topics.add(Box.createVerticalStrut(7));
        topics.add(topicChip("MySQL · TCP · WebSocket"));
        topics.add(Box.createVerticalStrut(8));
        JLabel note = wrappedNote("Thông tin tĩnh về ứng dụng, không phải bộ lọc bài viết.", 220);
        note.setFont(note.getFont().deriveFont(11f));
        topics.add(note);
        column.add(topics);
        column.setPreferredSize(new Dimension(272, 100));
        return column;
    }

    private JPanel infoLine(String title, String description) {
        JPanel row = new JPanel(new BorderLayout(8, 2));
        row.setOpaque(false);
        JLabel icon = new JLabel(title.substring(0, 1));
        icon.setOpaque(true);
        icon.setBackground(ForumTheme.ACCENT_SOFT);
        icon.setForeground(ForumTheme.ACCENT_DARK);
        icon.setHorizontalAlignment(SwingConstants.CENTER);
        icon.setPreferredSize(new Dimension(30, 30));
        JLabel text = new JLabel("<html><b>" + title + "</b><br><font color='#63708A'>" + description + "</font></html>");
        row.add(icon, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(240, 48));
        return row;
    }

    private JLabel wrappedNote(String text, int width) {
        JLabel label = new JLabel("<html><div style='width:" + width + "px;color:#63708A'>" + text + "</div></html>");
        label.setForeground(ForumTheme.MUTED);
        label.setFont(label.getFont().deriveFont(12f));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JLabel topicChip(String text) {
        JLabel chip = new JLabel(text);
        chip.setOpaque(true);
        chip.setBackground(ForumTheme.ACCENT_SOFT);
        chip.setForeground(ForumTheme.ACCENT_DARK);
        chip.setBorder(new EmptyBorder(6, 9, 6, 9));
        chip.setAlignmentX(Component.LEFT_ALIGNMENT);
        return chip;
    }

    private JPanel buildCenterColumn() {
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        JPanel titleStack = new JPanel();
        titleStack.setOpaque(false);
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.add(ForumTheme.heading("Bảng tin cộng đồng", 26f));
        titleStack.add(Box.createVerticalStrut(4));
        titleStack.add(ForumTheme.muted("Những cuộc trò chuyện mới nhất"));
        titleRow.add(titleStack, BorderLayout.WEST);
        JButton refresh = ForumTheme.softButton("Làm mới");
        refresh.addActionListener(e -> refreshFeed());
        titleRow.add(refresh, BorderLayout.EAST);
        top.add(titleRow);
        top.add(Box.createVerticalStrut(16));
        if (!guest) top.add(buildComposer());
        else {
            JPanel guestNote = ForumTheme.card();
            guestNote.setLayout(new BorderLayout(10, 0));
            guestNote.add(wrappedNote("Bạn đang xem với tư cách khách. Đăng nhập để tham gia thảo luận.", 300), BorderLayout.CENTER);
            JButton login = ForumTheme.primaryButton("Đăng nhập");
            login.addActionListener(e -> openLogin());
            guestNote.add(login, BorderLayout.EAST);
            top.add(guestNote);
        }
        top.add(Box.createVerticalStrut(12));
        status = ForumTheme.muted("Đang kết nối tới diễn đàn...");
        status.setBorder(new EmptyBorder(0, 3, 2, 3));
        top.add(status);
        center.add(top, BorderLayout.NORTH);

        feedPanel = new FeedPanel();
        feedPanel.setOpaque(false);
        feedPanel.setLayout(new BoxLayout(feedPanel, BoxLayout.Y_AXIS));
        feedScroll = new JScrollPane(feedPanel);
        feedScroll.setBorder(BorderFactory.createEmptyBorder());
        feedScroll.setOpaque(false);
        feedScroll.getViewport().setOpaque(false);
        feedScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        feedScroll.getVerticalScrollBar().setUnitIncrement(20);
        feedScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { fitPreviews(); }
        });
        center.add(feedScroll, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildComposer() {
        JPanel card = ForumTheme.card();
        card.setLayout(new BorderLayout(12, 8));
        JPanel entry = new JPanel(new BorderLayout(10, 0));
        entry.setOpaque(false);
        entry.add(ForumTheme.avatar(username, 40), BorderLayout.WEST);
        composer = new JTextArea(3, 32);
        composer.setLineWrap(true);
        composer.setWrapStyleWord(true);
        composer.setFont(composer.getFont().deriveFont(14f));
        composer.setForeground(ForumTheme.INK);
        composer.setBackground(new Color(247, 248, 252));
        composer.setBorder(new EmptyBorder(10, 12, 10, 12));
        composer.setToolTipText("Nội dung bài viết; có thể xuống dòng và dùng emoji");
        composer.getAccessibleContext().setAccessibleName("Nội dung bài viết");
        JScrollPane inputScroll = new JScrollPane(composer);
        inputScroll.setBorder(BorderFactory.createLineBorder(ForumTheme.LINE));
        inputScroll.setPreferredSize(new Dimension(450, 76));
        entry.add(inputScroll, BorderLayout.CENTER);
        card.add(ForumTheme.heading("Bạn đang nghĩ gì?", 14f), BorderLayout.NORTH);
        card.add(entry, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton photo = ForumTheme.softButton("Đính kèm ảnh");
        JButton post = ForumTheme.primaryButton("Đăng bài");
        attachmentStatus = ForumTheme.muted(" ");
        actions.add(photo);
        actions.add(attachmentStatus);
        actions.add(Box.createHorizontalGlue());
        actions.add(post);
        card.add(actions, BorderLayout.SOUTH);
        photo.addActionListener(e -> chooseImage());
        post.addActionListener(e -> createPost());
        return card;
    }

    private void applyResponsiveColumns() {
        if (contentPanel == null || centerColumn == null) return;
        int width = getWidth();
        contentPanel.remove(leftSidebar);
        contentPanel.remove(rightSidebar);
        if (width >= 1180) {
            contentPanel.add(leftSidebar, BorderLayout.WEST);
            contentPanel.add(rightSidebar, BorderLayout.EAST);
        }
        contentPanel.revalidate();
        contentPanel.repaint();
        SwingUtilities.invokeLater(this::fitPreviews);
    }

    private Response call(String command, Map<String, Object> data) throws Exception {
        try (TcpClient client = new TcpClient(host, port)) {
            return client.call(command, token, data);
        }
    }

    private void chooseImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh đính kèm (tối đa 5 MiB)");
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            var file = chooser.getSelectedFile();
            byte[] bytes = Files.readAllBytes(file.toPath());
            if (bytes.length > 5 * 1024 * 1024) throw new IllegalArgumentException("Ảnh tối đa 5 MiB.");
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) throw new IllegalArgumentException("Chỉ nhận ảnh JPEG, PNG hoặc GIF hợp lệ.");
            imageBase64 = Base64.getEncoder().encodeToString(bytes);
            imageName = file.getName();
            attachmentStatus.setText("Đã chọn: " + imageName);
        } catch (Exception ex) {
            attachmentStatus.setText(ex.getMessage() == null ? "Không đọc được ảnh." : ex.getMessage());
        }
    }

    private Map<String, Object> content() {
        Map<String, Object> data = new HashMap<>();
        data.put("body", composer.getText());
        if (imageBase64 != null) {
            data.put("imageBase64", imageBase64);
            data.put("originalName", imageName);
        }
        return data;
    }

    private void createPost() {
        if (composer.getText().trim().isEmpty() && imageBase64 == null) {
            setStatus("Nhập nội dung hoặc chọn ảnh trước.", true);
            return;
        }
        composer.setEnabled(false);
        setStatus("Đang đăng bài...", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception { return call("POST", content()); }
            @Override protected void done() {
                composer.setEnabled(true);
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    composer.setText("");
                    imageBase64 = null;
                    imageName = null;
                    attachmentStatus.setText(" ");
                    setStatus("Bài viết đã được đăng.", false);
                    refreshFeed();
                } catch (Exception ex) { setStatus(message(ex), true); }
            }
        }.execute();
    }

    private void refreshFeed() {
        setStatus("Đang tải bảng tin...", false);
        new SwingWorker<List<Map<String, Object>>, Void>() {
            @Override protected List<Map<String, Object>> doInBackground() throws Exception {
                Response response = call("LIST", Map.of());
                if (!response.ok) throw new IllegalArgumentException(response.message);
                List<Map<String, Object>> posts = (List<Map<String, Object>>) response.data;
                for (Map<String, Object> post : posts) {
                    long postId = ((Number) post.get("id")).longValue();
                    Response comments = call("COMMENTS", Map.of("postId", postId));
                    Response attachments = call("ATTACHMENTS", Map.of("postId", postId));
                    post.put("_comments", comments.ok ? comments.data : List.of());
                    post.put("_attachments", attachments.ok ? attachments.data : List.of());
                }
                return posts;
            }
            @Override protected void done() {
                try {
                    List<Map<String, Object>> posts = get();
                    render(posts);
                    setStatus(posts.isEmpty() ? "Chưa có bài viết nào." : "Đã cập nhật bảng tin.", false);
                } catch (Exception ex) {
                    setStatus(message(ex), true);
                    if (feedPanel.getComponentCount() == 0) showEmpty("Không tải được bảng tin. Kiểm tra server rồi chọn Làm mới.");
                }
            }
        }.execute();
    }

    private void render(List<Map<String, Object>> posts) {
        feedPanel.removeAll();
        imagePreviews.clear();
        if (posts.isEmpty()) showEmpty("Chưa có bài viết nào. Hãy bắt đầu cuộc trò chuyện đầu tiên.");
        for (Map<String, Object> post : posts) {
            JPanel card = postCard(post);
            card.setAlignmentX(Component.CENTER_ALIGNMENT);
            feedPanel.add(card);
            feedPanel.add(Box.createVerticalStrut(14));
        }
        feedPanel.revalidate();
        feedPanel.repaint();
    }

    private void showEmpty(String text) {
        JPanel empty = ForumTheme.card();
        empty.setLayout(new BorderLayout());
        JLabel message = ForumTheme.muted(text);
        empty.add(message, BorderLayout.CENTER);
        empty.setMaximumSize(new Dimension(900, 100));
        empty.setAlignmentX(Component.CENTER_ALIGNMENT);
        feedPanel.add(empty);
    }

    private JPanel postCard(Map<String, Object> post) {
        long id = ((Number) post.get("id")).longValue();
        JPanel card = ForumTheme.card();
        card.setLayout(new GridBagLayout());
        card.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.setMaximumSize(new Dimension(900, Integer.MAX_VALUE));

        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        JPanel authorBlock = new JPanel(new BorderLayout(10, 0));
        authorBlock.setOpaque(false);
        String authorName = String.valueOf(post.get("author"));
        authorBlock.add(ForumTheme.avatar(authorName, 42), BorderLayout.WEST);
        JPanel authorInfo = new JPanel();
        authorInfo.setOpaque(false);
        authorInfo.setLayout(new BoxLayout(authorInfo, BoxLayout.Y_AXIS));
        authorInfo.add(ForumTheme.heading(authorName, 14f));
        authorInfo.add(Box.createVerticalStrut(3));
        authorInfo.add(ForumTheme.muted(String.valueOf(post.get("created")) + "  ·  Công khai"));
        authorBlock.add(authorInfo, BorderLayout.CENTER);
        head.add(authorBlock, BorderLayout.CENTER);

        JButton menu = ForumTheme.softButton("Tùy chọn");
        menu.setToolTipText("Mở thao tác phù hợp với quyền của bạn");
        JPopupMenu popup = new JPopupMenu();
        JMenuItem refresh = new JMenuItem("Làm mới bảng tin");
        refresh.addActionListener(e -> refreshFeed());
        popup.add(refresh);
        if (!guest && username.equals(authorName)) {
            JMenuItem delete = new JMenuItem("Xóa bài viết của tôi");
            delete.addActionListener(e -> confirmDeletePost(id));
            popup.add(delete);
        }
        menu.addActionListener(e -> popup.show(menu, 0, menu.getHeight()));
        head.add(menu, BorderLayout.EAST);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, head);

        JLabel subject = ForumTheme.heading("Bài viết  #" + id, 12f);
        subject.setForeground(ForumTheme.ACCENT_DARK);
        subject.setBorder(new EmptyBorder(14, 2, 2, 2));
        subject.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, subject);
        JTextArea body = new JTextArea(String.valueOf(post.get("body")));
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setFocusable(true);
        body.setOpaque(false);
        body.setForeground(ForumTheme.INK);
        body.setFont(body.getFont().deriveFont(15f));
        body.setBorder(new EmptyBorder(4, 2, 12, 2));
        body.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, body);
        addAttachments(card, post);

        JPanel stats = new JPanel(new BorderLayout());
        stats.setOpaque(false);
        JLabel counts = ForumTheme.muted(number(post.get("likes")) + " lượt thích   ·   " + number(post.get("comments")) + " bình luận");
        JLabel score = new JLabel("★  " + String.format(Locale.ROOT, "%.1f", ((Number) post.get("average")).doubleValue()));
        score.setForeground(new Color(151, 101, 20));
        score.setFont(score.getFont().deriveFont(Font.BOLD, 13f));
        stats.add(counts, BorderLayout.WEST);
        stats.add(score, BorderLayout.EAST);
        stats.setBorder(new EmptyBorder(10, 2, 8, 2));
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, stats);
        addCardRow(card, new javax.swing.JSeparator());

        JPanel actions = new JPanel(new java.awt.GridLayout(1, 3, 8, 0));
        actions.setOpaque(false);
        JButton like = ForumTheme.softButton(Boolean.TRUE.equals(post.get("liked")) ? "Đã thích" : "Thích");
        like.setEnabled(!guest);
        like.setToolTipText(guest ? "Đăng nhập để thích bài viết" : "Thích hoặc bỏ thích bài viết");
        JButton commentsToggle = ForumTheme.softButton("Bình luận (" + number(post.get("comments")) + ")");
        JButton share = ForumTheme.softButton("Chia sẻ tham chiếu");
        actions.add(like);
        actions.add(commentsToggle);
        actions.add(share);
        actions.setBorder(new EmptyBorder(8, 0, 8, 0));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, actions);

        JPanel comments = buildComments(post, id);
        comments.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, comments);
        commentsToggle.addActionListener(e -> {
            comments.setVisible(!comments.isVisible());
            commentsToggle.setText((comments.isVisible() ? "Ẩn bình luận" : "Xem bình luận") + " (" + number(post.get("comments")) + ")");
            card.revalidate();
            card.repaint();
        });
        like.addActionListener(e -> runAction("LIKE", Map.of("postId", id), this::refreshFeed));
        share.addActionListener(e -> copyReference(id));

        if (!guest) {
            JPanel rating = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
            rating.setOpaque(false);
            rating.add(ForumTheme.muted("Đánh giá bài viết:"));
            JComboBox<Integer> stars = new JComboBox<>(new Integer[]{1, 2, 3, 4, 5});
            stars.setSelectedItem(5);
            JButton rate = ForumTheme.softButton("Gửi đánh giá");
            rating.add(stars);
            rating.add(rate);
            rating.setAlignmentX(Component.LEFT_ALIGNMENT);
            rate.addActionListener(e -> runAction("RATE", Map.of("postId", id, "stars", stars.getSelectedItem()), this::refreshFeed));
            addCardRow(card, rating);
            addCardRow(card, buildCommentComposer(id, null));
        }
        return card;
    }

    private JPanel buildComments(Map<String, Object> post, long postId) {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(new Color(247, 248, 252));
        list.setBorder(new EmptyBorder(9, 10, 7, 10));
        List<?> rows = (List<?>) post.getOrDefault("_comments", List.of());
        if (rows.isEmpty()) {
            JLabel empty = ForumTheme.muted("Chưa có bình luận.");
            empty.setBorder(new EmptyBorder(3, 2, 3, 2));
            list.add(empty);
        }
        for (Object item : rows) {
            Map<String, Object> commentData = (Map<String, Object>) item;
            long commentId = ((Number) commentData.get("id")).longValue();
            boolean reply = commentData.get("parentId") != null;
            JPanel row = new JPanel(new BorderLayout(8, 3));
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(5, reply ? 22 : 2, 5, 2));
            row.add(ForumTheme.avatar(String.valueOf(commentData.get("author")), 30), BorderLayout.WEST);
            JTextArea text = new JTextArea(String.valueOf(commentData.get("body")));
            text.setLineWrap(true);
            text.setWrapStyleWord(true);
            text.setEditable(false);
            text.setFocusable(true);
            text.setOpaque(true);
            text.setBackground(Color.WHITE);
            text.setForeground(ForumTheme.INK);
            text.setBorder(new EmptyBorder(7, 9, 7, 9));
            text.setFont(text.getFont().deriveFont(13f));
            JPanel bubble = new JPanel(new BorderLayout(0, 3));
            bubble.setOpaque(false);
            bubble.add(ForumTheme.heading(String.valueOf(commentData.get("author")), 12f), BorderLayout.NORTH);
            bubble.add(text, BorderLayout.CENTER);
            bubble.add(ForumTheme.muted(String.valueOf(commentData.get("created"))), BorderLayout.SOUTH);
            row.add(bubble, BorderLayout.CENTER);
            if (!guest) {
                JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
                controls.setOpaque(false);
                JButton replyButton = ForumTheme.softButton("Trả lời");
                replyButton.addActionListener(e -> promptReply(postId, commentId));
                controls.add(replyButton);
                String commentAuthor = String.valueOf(commentData.get("author"));
                if (username.equals(commentAuthor)) {
                    JButton deleteButton = ForumTheme.softButton("Xóa");
                    deleteButton.addActionListener(e -> confirmDeleteComment(commentId));
                    controls.add(deleteButton);
                }
                row.add(controls, BorderLayout.EAST);
            }
            list.add(row);
        }
        return list;
    }

    private JPanel buildCommentComposer(long postId, Long parentId) {
        JPanel composerPanel = new JPanel(new BorderLayout(8, 0));
        composerPanel.setOpaque(false);
        composerPanel.setBorder(new EmptyBorder(8, 0, 2, 0));
        JTextField field = new JTextField();
        ForumTheme.styleField(field);
        field.setToolTipText("Viết bình luận...");
        field.getAccessibleContext().setAccessibleName("Viết bình luận");
        JButton send = ForumTheme.primaryButton("Gửi");
        Runnable submit = () -> {
            String text = field.getText().trim();
            if (text.isEmpty()) return;
            Map<String, Object> data = new HashMap<>();
            data.put("postId", postId);
            data.put("body", text);
            if (parentId != null) data.put("parentId", parentId);
            runAction("COMMENT", data, () -> { field.setText(""); send.setEnabled(true); refreshFeed(); });
        };
        send.addActionListener(e -> submit.run());
        field.addActionListener(e -> submit.run());
        composerPanel.add(ForumTheme.avatar(username, 32), BorderLayout.WEST);
        composerPanel.add(field, BorderLayout.CENTER);
        composerPanel.add(send, BorderLayout.EAST);
        return composerPanel;
    }

    private void addAttachments(JPanel card, Map<String, Object> post) {
        Object value = post.get("_attachments");
        if (!(value instanceof List<?> files) || files.isEmpty()) return;
        for (Object item : files) {
            Map<String, Object> file = (Map<String, Object>) item;
            long id = ((Number) file.get("id")).longValue();
            JButton preview = new JButton("Đang tải ảnh đính kèm...");
            preview.setToolTipText(String.valueOf(file.get("name")) + " · mở ảnh lớn");
            preview.setHorizontalAlignment(SwingConstants.CENTER);
            preview.setPreferredSize(new Dimension(380, 64));
            preview.setMaximumSize(new Dimension(900, 600));
            preview.setAlignmentX(Component.LEFT_ALIGNMENT);
            preview.getAccessibleContext().setAccessibleName("Ảnh đính kèm; mở để xem kích thước lớn");
            preview.addActionListener(e -> showAttachment(id));
            addCardRow(card, preview);
            addCardRow(card, Box.createVerticalStrut(5));
            loadAttachmentPreview(preview, id);
        }
    }

    /** Place each feed section in a full-width grid row with a shared left edge. */
    private static void addCardRow(JPanel card, Component component) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = card.getComponentCount();
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, 0, 0);
        card.add(component, constraints);
    }

    private void loadAttachmentPreview(JButton target, long id) {
        new SwingWorker<BufferedImage, Void>() {
            @Override protected BufferedImage doInBackground() throws Exception {
                Response response = call("GET_ATTACHMENT", Map.of("id", id));
                if (!response.ok) throw new IllegalArgumentException(response.message);
                Map<?, ?> data = (Map<?, ?>) response.data;
                byte[] bytes = Base64.getDecoder().decode(String.valueOf(data.get("imageBase64")));
                return ImageIO.read(new ByteArrayInputStream(bytes));
            }
            @Override protected void done() {
                try {
                    BufferedImage image = get();
                    if (image == null) throw new IllegalArgumentException("Tệp không phải ảnh đọc được.");
                    Preview preview = new Preview(id, target, image);
                    imagePreviews.add(preview);
                    fitPreview(preview);
                } catch (Exception ex) {
                    Container parent = target.getParent();
                    if (parent != null) {
                        parent.remove(target);
                        parent.revalidate();
                        parent.repaint();
                    }
                    setStatus("Không hiển thị được ảnh đính kèm.", true);
                }
            }
        }.execute();
    }

    private void fitPreviews() {
        for (Preview preview : imagePreviews) fitPreview(preview);
    }

    private void fitPreview(Preview preview) {
        int imageWidth = preview.image.getWidth();
        int imageHeight = preview.image.getHeight();
        // Base the preview on the live feed column width. The card can retain its
        // previous preferred width briefly while the frame is being resized.
        int columnWidth = centerColumn.getWidth();
        if (columnWidth <= 0) columnWidth = feedScroll.getViewport().getExtentSize().width;
        if (columnWidth <= 0) {
            columnWidth = preview.button.getParent() == null
                    ? 380 : preview.button.getParent().getWidth();
        }
        int available = Math.max(160, Math.min(760, columnWidth - 48));
        double scale = Math.min(1.0, Math.min((double) available / imageWidth, 560.0 / imageHeight));
        int width = Math.max(1, (int) (imageWidth * scale));
        int height = Math.max(1, (int) (imageHeight * scale));
        preview.button.setText("");
        preview.button.setIcon(new ImageIcon(preview.image.getScaledInstance(width, height, java.awt.Image.SCALE_SMOOTH)));
        preview.button.setPreferredSize(new Dimension(width, height));
        preview.button.setMaximumSize(new Dimension(width, height));
        preview.button.setAlignmentX(Component.CENTER_ALIGNMENT);
        preview.button.setBackground(ForumTheme.CANVAS);
        preview.button.setOpaque(true);
        preview.button.revalidate();
        preview.button.repaint();
        Container card = preview.button.getParent();
        if (card != null) {
            card.revalidate();
            card.repaint();
        }
        if (feedPanel != null) {
            feedPanel.revalidate();
            feedPanel.repaint();
        }
    }

    private void showAttachment(long id) {
        for (Preview preview : imagePreviews) {
            if (preview.id != id) continue;
            int width = preview.image.getWidth(), height = preview.image.getHeight();
            double scale = Math.min(1.0, Math.min(1100.0 / width, 760.0 / height));
            JLabel view = new JLabel(new ImageIcon(preview.image.getScaledInstance(
                    Math.max(1, (int) (width * scale)), Math.max(1, (int) (height * scale)), java.awt.Image.SCALE_SMOOTH)));
            JScrollPane pane = new JScrollPane(view);
            pane.setPreferredSize(new Dimension(Math.min(1140, Math.max(360, (int) (width * scale) + 24)),
                    Math.min(800, Math.max(240, (int) (height * scale) + 24))));
            JOptionPane.showMessageDialog(this, pane, "Ảnh đính kèm", JOptionPane.PLAIN_MESSAGE);
            return;
        }
        setStatus("Ảnh đính kèm chưa tải xong.", false);
    }

    private void confirmDeletePost(long id) {
        if (JOptionPane.showConfirmDialog(this, "Chuyển bài viết sang trạng thái đã xóa?", "Xác nhận", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION) runAction("DELETE_POST", Map.of("id", id), this::refreshFeed);
    }

    private void confirmDeleteComment(long id) {
        if (JOptionPane.showConfirmDialog(this, "Xóa mềm bình luận này?", "Xác nhận", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION) runAction("DELETE_COMMENT", Map.of("id", id), this::refreshFeed);
    }

    private void promptReply(long postId, long commentId) {
        String reply = JOptionPane.showInputDialog(this, "Nội dung trả lời");
        if (reply == null || reply.isBlank()) return;
        runAction("COMMENT", Map.of("postId", postId, "parentId", commentId, "body", reply.trim()), this::refreshFeed);
    }

    private void copyReference(long id) {
        try {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new java.awt.datatransfer.StringSelection("Bài viết #" + id + " trên Realtime Forum"), null);
            setStatus("Đã sao chép mã tham chiếu bài viết.", false);
        } catch (Exception ex) { setStatus("Không thể truy cập clipboard.", true); }
    }

    private void runAction(String command, Map<String, Object> data, Runnable success) {
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception { return call(command, data); }
            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    setStatus("Đã cập nhật.", false);
                    success.run();
                } catch (Exception ex) { setStatus(message(ex), true); }
            }
        }.execute();
    }

    private void connectEvents() {
        try {
            Endpoint endpoint = new ClientEndpoint(this);
            ws = ClientManager.createClient().connectToServer(endpoint,
                    ClientEndpointConfig.Builder.create().build(), URI.create("ws://" + host + ":" + (port + 1) + "/events"));
            setStatus("Đã kết nối realtime.", false);
        } catch (Exception ex) { setStatus("Chưa kết nối realtime: " + message(ex), true); }
    }

    private void closeEvents() {
        try { if (ws != null && ws.isOpen()) ws.close(); } catch (Exception ignored) { }
    }

    private void openLogin() {
        closeEvents();
        new LoginFrame().setVisible(true);
        dispose();
    }

    private void onEvent(String json) {
        SwingUtilities.invokeLater(() -> {
            try {
                Map<?, ?> event = gson.fromJson(json, Map.class);
                String type = String.valueOf(event.get("type"));
                if (Set.of("POST", "COMMENT", "LIKE", "RATE", "DELETE_POST", "DELETE_COMMENT").contains(type)) refreshFeed();
            } catch (Exception ignored) { }
        });
    }

    private void setStatus(String text, boolean error) {
        if (status == null) return;
        status.setText(text == null || text.isBlank() ? " " : text);
        status.setForeground(error ? new Color(176, 51, 59) : ForumTheme.MUTED);
    }

    private String message(Exception error) {
        Throwable cause = error.getCause() == null ? error : error.getCause();
        return cause.getMessage() == null ? "Có lỗi khi kết nối server." : cause.getMessage();
    }

    private String number(Object value) { return value instanceof Number number ? String.valueOf(number.intValue()) : String.valueOf(value); }
    private String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }

    private static final class Preview {
        final long id;
        final JButton button;
        final BufferedImage image;
        Preview(long id, JButton button, BufferedImage image) { this.id = id; this.button = button; this.image = image; }
    }

    private static final class ClientEndpoint extends Endpoint {
        private final ClientFrame ui;
        ClientEndpoint(ClientFrame ui) { this.ui = ui; }
        @Override public void onOpen(Session session, EndpointConfig config) {
            session.addMessageHandler(String.class, ui::onEvent);
        }
    }

    private static final class FeedPanel extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) { return 24; }
        @Override public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(24, (orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width) - 24);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
