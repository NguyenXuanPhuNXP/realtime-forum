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
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import org.glassfish.tyrus.client.ClientManager;

public class frmClient extends JFrame {
    private final String host, token, username;
    private final int port;
    private final boolean guest;
    //GEN-BEGIN:variables
    private JPanel rootPanel, topBarPanel, contentPanel, leftSidebar, rightSidebar, centerColumn, pageStack;
    private JLabel topBarPreview, leftPreview, centerPreview, rightPreview;
    private JTextArea leftMenuPreview, postPreview, rightInfoPreview;
    private JButton accountPreview, feedActionPreview;
    //GEN-END:variables
    private JPanel feedPanel, composePage;
    private JScrollPane feedScroll;
    private JTextArea composer;
    private JLabel status, composeStatus, composeAttachmentStatus;
    private JButton publishButton, attachPhotoButton;
    private String imageBase64, imageName;
    private Session ws;
    private final Gson gson = new Gson();
    private final List<Preview> imagePreviews = new ArrayList<>();
    private final Map<String, String> replyRequestIds = new LinkedHashMap<>();
    private Timer resizeTimer;
    private Timer feedRefreshTimer;
    private SwingWorker<List<Map<String, Object>>, Void> feedWorker;
    private boolean refreshPending;
    private SwingWorker<List<ScaledPreview>, Void> previewWorker;
    private int previewGeneration;
    private boolean leftVisible, rightVisible;

    public frmClient(String host, int port, String token, String username) {
        this.host = host;
        this.port = port;
        this.token = token;
        this.username = username;
        this.guest = token == null;
        initComponents();
        installRuntimePanels();
        setLocationRelativeTo(null);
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
        setMinimumSize(new Dimension(420, 480));
        setSize(1380, 900);

        rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(ForumTheme.CANVAS);
        topBarPanel = new JPanel(new BorderLayout());
        topBarPreview = new JLabel("Realtime Forum", SwingConstants.CENTER);
        topBarPreview.setOpaque(true);
        topBarPreview.setBackground(ForumTheme.SURFACE);
        topBarPreview.setForeground(ForumTheme.MUTED);
        topBarPanel.setPreferredSize(new Dimension(1000, 52));
        topBarPanel.add(topBarPreview, BorderLayout.CENTER);
        accountPreview = new JButton("Tài khoản");
        accountPreview.setEnabled(false);
        topBarPanel.add(accountPreview, BorderLayout.EAST);
        rootPanel.add(topBarPanel, BorderLayout.NORTH);

        pageStack = new JPanel(new BorderLayout());
        pageStack.setBackground(ForumTheme.CANVAS);
        contentPanel = new JPanel(new BorderLayout(18, 0));
        contentPanel.setBackground(ForumTheme.CANVAS);
        contentPanel.setBorder(new EmptyBorder(22, 24, 22, 24));

        leftSidebar = new JPanel(new BorderLayout());
        leftPreview = new JLabel("Điều hướng", SwingConstants.CENTER);
        leftSidebar.setPreferredSize(new Dimension(220, 620));
        leftSidebar.add(leftPreview, BorderLayout.NORTH);
        leftMenuPreview = new JTextArea("Bảng tin · Soạn bài · Về diễn đàn");
        leftMenuPreview.setEditable(false);
        leftMenuPreview.setLineWrap(true);
        leftSidebar.add(leftMenuPreview, BorderLayout.CENTER);
        centerColumn = new JPanel(new BorderLayout());
        centerPreview = new JLabel("Bảng tin · Soạn bài · Bài đăng", SwingConstants.CENTER);
        centerColumn.setPreferredSize(new Dimension(560, 620));
        centerColumn.add(centerPreview, BorderLayout.NORTH);
        postPreview = new JTextArea("Bài đăng · Ảnh · Bình luận · Trả lời · Đánh giá");
        postPreview.setEditable(false);
        postPreview.setLineWrap(true);
        postPreview.setWrapStyleWord(true);
        centerColumn.add(postPreview, BorderLayout.CENTER);
        feedActionPreview = new JButton("Thích   Bình luận   Đánh giá");
        feedActionPreview.setEnabled(false);
        centerColumn.add(feedActionPreview, BorderLayout.SOUTH);
        rightSidebar = new JPanel(new BorderLayout());
        rightPreview = new JLabel("Cộng đồng", SwingConstants.CENTER);
        rightSidebar.setPreferredSize(new Dimension(260, 620));
        rightSidebar.add(rightPreview, BorderLayout.NORTH);
        rightInfoPreview = new JTextArea("Hoạt động · Chủ đề · Java · Swing · WebSocket");
        rightInfoPreview.setEditable(false);
        rightInfoPreview.setLineWrap(true);
        rightSidebar.add(rightInfoPreview, BorderLayout.CENTER);
        contentPanel.add(leftSidebar, BorderLayout.WEST);
        contentPanel.add(centerColumn, BorderLayout.CENTER);
        contentPanel.add(rightSidebar, BorderLayout.EAST);
        pageStack.add(contentPanel, BorderLayout.CENTER);
        rootPanel.add(pageStack, BorderLayout.CENTER);
        setContentPane(rootPanel);

        resizeTimer = new Timer(140, e -> {
            applyResponsiveColumns();
            schedulePreviewFit();
        });
        resizeTimer.setRepeats(false);
        feedRefreshTimer = new Timer(180, e -> refreshFeedNow());
        feedRefreshTimer.setRepeats(false);
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { resizeTimer.restart(); }
        });
    }
    //GEN-END:initComponents

    private JLabel designPreview(String text) {
        JLabel preview = new JLabel(text, SwingConstants.CENTER);
        preview.setOpaque(true);
        preview.setBackground(ForumTheme.SURFACE);
        preview.setForeground(ForumTheme.MUTED);
        preview.setBorder(BorderFactory.createLineBorder(ForumTheme.LINE));
        return preview;
    }

    private void installRuntimePanels() {
        topBarPanel.removeAll();
        topBarPanel.add(buildTopBar(), BorderLayout.CENTER);
        leftSidebar.removeAll();
        leftSidebar.add(buildLeftSidebar(), BorderLayout.CENTER);
        rightSidebar.removeAll();
        rightSidebar.add(buildRightSidebar(), BorderLayout.CENTER);
        centerColumn.removeAll();
        centerColumn.add(buildCenterColumn(), BorderLayout.CENTER);
        composePage = buildComposePage();
        applyResponsiveColumns();
    }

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
        compose.setToolTipText(guest ? "Đăng nhập để đăng bài" : "Mở trang soạn bài");
        compose.addActionListener(e -> showComposePage());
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
        if (!guest) {
            JPanel composePrompt = ForumTheme.card();
            composePrompt.setLayout(new BorderLayout(12, 0));
            composePrompt.add(ForumTheme.avatar(username, 40), BorderLayout.WEST);
            JButton openComposer = ForumTheme.softButton("Bạn đang nghĩ gì?  ·  Mở trang soạn bài");
            openComposer.setHorizontalAlignment(SwingConstants.LEFT);
            openComposer.getAccessibleContext().setAccessibleName("Mở trang soạn bài");
            openComposer.addActionListener(e -> showComposePage());
            composePrompt.add(openComposer, BorderLayout.CENTER);
            top.add(composePrompt);
        }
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
            @Override public void componentResized(ComponentEvent e) { schedulePreviewFit(); }
        });
        center.add(feedScroll, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildComposePage() {
        JPanel page = new JPanel(new BorderLayout(0, 14));
        page.setBackground(ForumTheme.CANVAS);
        page.setBorder(new EmptyBorder(18, 24, 22, 24));

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JButton back = ForumTheme.softButton("←  Quay lại bảng tin");
        back.addActionListener(e -> showFeedPage());
        heading.add(back, BorderLayout.WEST);
        JPanel title = new JPanel();
        title.setOpaque(false);
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(ForumTheme.heading("Soạn bài viết", 24f));
        title.add(Box.createVerticalStrut(4));
        title.add(ForumTheme.muted("Chia sẻ nội dung với cộng đồng Realtime Forum."));
        heading.add(title, BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);

        JPanel card = ForumTheme.card();
        card.setLayout(new BorderLayout(12, 14));
        JPanel editor = new JPanel(new BorderLayout(12, 10));
        editor.setOpaque(false);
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
        inputScroll.setMinimumSize(new Dimension(0, 150));
        inputScroll.setPreferredSize(new Dimension(680, 260));
        editor.add(ForumTheme.avatar(username, 42), BorderLayout.WEST);
        editor.add(inputScroll, BorderLayout.CENTER);
        card.add(editor, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        JPanel attachment = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        attachment.setOpaque(false);
        attachPhotoButton = ForumTheme.softButton("Đính kèm ảnh");
        composeAttachmentStatus = ForumTheme.muted("Chưa chọn ảnh");
        attachment.add(attachPhotoButton);
        attachment.add(composeAttachmentStatus);
        actions.add(attachment, BorderLayout.WEST);
        publishButton = ForumTheme.primaryButton("Đăng bài");
        actions.add(publishButton, BorderLayout.EAST);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        composeStatus = ForumTheme.muted("Bài viết sẽ hiển thị trong bảng tin sau khi đăng.");
        composeStatus.setBorder(new EmptyBorder(0, 4, 0, 4));
        page.add(composeStatus, BorderLayout.SOUTH);
        attachPhotoButton.addActionListener(e -> chooseImage());
        publishButton.addActionListener(e -> createPost());
        return page;
    }

    private void applyResponsiveColumns() {
        if (contentPanel == null || centerColumn == null) return;
        int width = getWidth();
        boolean showLeft = width >= 900;
        boolean showRight = width >= 1260;
        boolean changed = showLeft != leftVisible || showRight != rightVisible;
        if (changed) {
            leftVisible = showLeft;
            rightVisible = showRight;
            contentPanel.remove(leftSidebar);
            contentPanel.remove(rightSidebar);
            if (leftVisible) contentPanel.add(leftSidebar, BorderLayout.WEST);
            if (rightVisible) contentPanel.add(rightSidebar, BorderLayout.EAST);
        }
        int horizontal = width < 600 ? 8 : width < 900 ? 14 : 24;
        int vertical = width < 600 ? 10 : 22;
        contentPanel.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        composePage.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        if (changed) {
            contentPanel.revalidate();
            contentPanel.repaint();
        }
    }

    private void showComposePage() {
        if (guest) { openLogin(); return; }
        pageStack.removeAll();
        pageStack.add(composePage, BorderLayout.CENTER);
        pageStack.revalidate();
        pageStack.repaint();
        SwingUtilities.invokeLater(() -> composer.requestFocusInWindow());
    }

    private void showFeedPage() {
        pageStack.removeAll();
        pageStack.add(contentPanel, BorderLayout.CENTER);
        pageStack.revalidate();
        pageStack.repaint();
        feedScroll.getVerticalScrollBar().setValue(0);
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
            composeAttachmentStatus.setText("Đã chọn: " + imageName);
        } catch (Exception ex) {
            composeAttachmentStatus.setText(ex.getMessage() == null ? "Không đọc được ảnh." : ex.getMessage());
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
        Map<String, Object> postData = content();

        composer.setEnabled(false);
        attachPhotoButton.setEnabled(false);
        publishButton.setEnabled(false);
        setStatus("Đang đăng bài...", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception { return call("POST", postData); }
            @Override protected void done() {
                composer.setEnabled(true);
                attachPhotoButton.setEnabled(true);
                publishButton.setEnabled(true);
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    composer.setText("");
                    imageBase64 = null;
                    imageName = null;
                    composeAttachmentStatus.setText("Chưa chọn ảnh");
                    setStatus("Bài viết đã được đăng.", false);
                    showFeedPage();
                    refreshFeed();
                } catch (Exception ex) { setStatus(message(ex), true); }
            }
        }.execute();
    }

    private void refreshFeed() {
        if (feedRefreshTimer == null) refreshFeedNow();
        else feedRefreshTimer.restart();
    }

    private void refreshFeedNow() {
        if (feedWorker != null && !feedWorker.isDone()) {
            refreshPending = true;
            return;
        }
        int previousScroll = feedScroll.getVerticalScrollBar().getValue();
        setStatus("Đang tải bảng tin...", false);
        feedWorker = new SwingWorker<List<Map<String, Object>>, Void>() {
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
                    render(posts, previousScroll);
                    setStatus(posts.isEmpty() ? "Chưa có bài viết nào." : "Đã cập nhật bảng tin.", false);
                } catch (Exception ex) {
                    setStatus(message(ex), true);
                    if (feedPanel.getComponentCount() == 0) showEmpty("Không tải được bảng tin. Kiểm tra server rồi chọn Làm mới.");
                } finally {
                    feedWorker = null;
                    if (refreshPending) {
                        refreshPending = false;
                        refreshFeed();
                    }
                }
            }
        };
        feedWorker.execute();
    }

    private void render(List<Map<String, Object>> posts, int previousScroll) {
        previewGeneration++;
        if (previewWorker != null) previewWorker.cancel(true);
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
        SwingUtilities.invokeLater(() -> {
            int max = feedScroll.getVerticalScrollBar().getMaximum() - feedScroll.getVerticalScrollBar().getVisibleAmount();
            feedScroll.getVerticalScrollBar().setValue(Math.min(previousScroll, Math.max(0, max)));
        });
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
            return list;
        }

        Map<Long, Map<String, Object>> commentsById = new LinkedHashMap<>();
        for (Object item : rows) {
            Map<String, Object> commentData = (Map<String, Object>) item;
            commentsById.put(((Number) commentData.get("id")).longValue(), commentData);
        }

        Map<Long, List<Map<String, Object>>> repliesByParent = new HashMap<>();
        List<CommentNode> topLevel = new ArrayList<>();
        for (Object item : rows) {
            Map<String, Object> commentData = (Map<String, Object>) item;
            Object parentValue = commentData.get("parentId");
            if (parentValue == null) {
                topLevel.add(new CommentNode(commentData, 0, false));
                continue;
            }
            long parentId = ((Number) parentValue).longValue();
            if (commentsById.containsKey(parentId)) {
                repliesByParent.computeIfAbsent(parentId, ignored -> new ArrayList<>()).add(commentData);
            } else {
                // Keep replies visible when their parent comment was soft-deleted.
                topLevel.add(new CommentNode(commentData, 0, true));
            }
        }

        Deque<CommentNode> pending = new ArrayDeque<>();
        for (int i = topLevel.size() - 1; i >= 0; i--) pending.push(topLevel.get(i));
        while (!pending.isEmpty()) {
            CommentNode node = pending.pop();
            Map<String, Object> commentData = node.data();
            long commentId = ((Number) commentData.get("id")).longValue();
            Object parentValue = commentData.get("parentId");
            Map<String, Object> parent = parentValue == null ? null
                    : commentsById.get(((Number) parentValue).longValue());
            list.add(buildCommentRow(commentData, parent, node.depth(), node.orphan(), postId));

            List<Map<String, Object>> children = repliesByParent.getOrDefault(commentId, List.of());
            for (int i = children.size() - 1; i >= 0; i--) {
                pending.push(new CommentNode(children.get(i), node.depth() + 1, false));
            }
        }
        return list;
    }

    private JPanel buildCommentRow(Map<String, Object> commentData, Map<String, Object> parent,
                                   int depth, boolean orphan, long postId) {
        long commentId = ((Number) commentData.get("id")).longValue();
        String author = String.valueOf(commentData.get("author"));
        JPanel row = new JPanel(new BorderLayout(8, 3));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(5, Math.min(92, 2 + depth * 22), 5, 2));
        row.add(ForumTheme.avatar(author, 30), BorderLayout.WEST);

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

        JPanel bubbleHeader = new JPanel();
        bubbleHeader.setOpaque(false);
        bubbleHeader.setLayout(new BoxLayout(bubbleHeader, BoxLayout.Y_AXIS));
        bubbleHeader.add(ForumTheme.heading(author, 12f));
        if (parent != null || orphan) {
            String context;
            if (parent == null) {
                context = "↳ Đang trả lời bình luận đã bị xóa";
            } else {
                String parentBody = String.valueOf(parent.get("body")).replaceAll("\\s+", " ").trim();
                String excerpt = parentBody.length() > 72 ? parentBody.substring(0, 69) + "…" : parentBody;
                context = "↳ Đang trả lời " + parent.get("author") + ": " + excerpt;
            }
            JLabel replyContext = ForumTheme.muted(context);
            replyContext.setFont(replyContext.getFont().deriveFont(Font.ITALIC, 11f));
            replyContext.setToolTipText(parent == null ? context
                    : "Đang trả lời " + parent.get("author") + ": " + parent.get("body"));
            bubbleHeader.add(replyContext);
        }

        JPanel bubble = new JPanel(new BorderLayout(0, 3));
        bubble.setOpaque(false);
        bubble.add(bubbleHeader, BorderLayout.NORTH);
        bubble.add(text, BorderLayout.CENTER);
        bubble.add(ForumTheme.muted(String.valueOf(commentData.get("created"))), BorderLayout.SOUTH);
        row.add(bubble, BorderLayout.CENTER);

        if (!guest) {
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            controls.setOpaque(false);
            JButton replyButton = ForumTheme.softButton("Trả lời");
            replyButton.addActionListener(e -> promptReply(postId, commentData, replyButton));
            controls.add(replyButton);
            if (username.equals(author)) {
                JButton deleteButton = ForumTheme.softButton("Xóa");
                deleteButton.addActionListener(e -> confirmDeleteComment(commentId));
                controls.add(deleteButton);
            }
            row.add(controls, BorderLayout.EAST);
        }
        return row;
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
        JLabel feedback = ForumTheme.muted(" ");
        feedback.getAccessibleContext().setAccessibleName("Trạng thái gửi bình luận");
        final String[] pendingBody = {null};
        final String[] requestId = {null};
        Runnable submit = () -> {
            String text = field.getText().trim();
            if (text.isEmpty() || !send.isEnabled()) return;
            if (!text.equals(pendingBody[0])) {
                pendingBody[0] = text;
                requestId[0] = UUID.randomUUID().toString();
            }
            Map<String, Object> data = new HashMap<>();
            data.put("postId", postId);
            data.put("body", text);
            data.put("requestId", requestId[0]);
            if (parentId != null) data.put("parentId", parentId);
            send.setEnabled(false);
            field.setEnabled(false);
            feedback.setText("Đang gửi bình luận…");
            new SwingWorker<Response, Void>() {
                @Override protected Response doInBackground() throws Exception { return call("COMMENT", data); }
                @Override protected void done() {
                    try {
                        Response response = get();
                        if (!response.ok) throw new IllegalArgumentException(response.message);
                        field.setText("");
                        pendingBody[0] = null;
                        requestId[0] = null;
                        feedback.setText("Đã gửi bình luận.");
                        setStatus("Đã cập nhật.", false);
                        refreshFeed();
                    } catch (Exception ex) {
                        String error = message(ex);
                        feedback.setText(error);
                        setStatus(error, true);
                    } finally {
                        field.setEnabled(true);
                        send.setEnabled(true);
                    }
                }
            }.execute();
        };
        send.addActionListener(e -> submit.run());
        field.addActionListener(e -> submit.run());
        composerPanel.add(ForumTheme.avatar(username, 32), BorderLayout.WEST);
        composerPanel.add(field, BorderLayout.CENTER);
        composerPanel.add(send, BorderLayout.EAST);
        composerPanel.add(feedback, BorderLayout.SOUTH);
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
                    schedulePreviewFit();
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

    private void schedulePreviewFit() {
        if (imagePreviews.isEmpty() || centerColumn == null) return;
        int generation = ++previewGeneration;
        if (previewWorker != null) previewWorker.cancel(true);
        List<PreviewSpec> specs = new ArrayList<>();
        for (Preview preview : imagePreviews) {
            int cardWidth = preview.button.getParent() == null ? centerColumn.getWidth() : preview.button.getParent().getWidth();
            int available = Math.max(240, Math.min(760, cardWidth - 36));
            specs.add(new PreviewSpec(preview, available));
        }
        previewWorker = new SwingWorker<>() {
            @Override protected List<ScaledPreview> doInBackground() {
                List<ScaledPreview> scaled = new ArrayList<>();
                for (PreviewSpec spec : specs) {
                    if (isCancelled()) break;
                    BufferedImage source = spec.preview().image;
                    double scale = Math.min(1.0, Math.min((double) spec.maxWidth() / source.getWidth(), 560.0 / source.getHeight()));
                    int width = Math.max(1, (int) (source.getWidth() * scale));
                    int height = Math.max(1, (int) (source.getHeight() * scale));
                    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D graphics = image.createGraphics();
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                    graphics.drawImage(source, 0, 0, width, height, null);
                    graphics.dispose();
                    scaled.add(new ScaledPreview(spec.preview(), image, width, height));
                }
                return scaled;
            }
            @Override protected void done() {
                if (isCancelled() || generation != previewGeneration) return;
                try {
                    for (ScaledPreview result : get()) {
                        JButton button = result.preview().button;
                        if (button.getParent() == null) continue;
                        button.setText("");
                        button.setIcon(new ImageIcon(result.image()));
                        button.setPreferredSize(new Dimension(result.width(), result.height()));
                        button.setMaximumSize(new Dimension(760, 560));
                        button.setBackground(ForumTheme.CANVAS);
                        button.setOpaque(true);
                    }
                    feedPanel.revalidate();
                    feedPanel.repaint();
                } catch (Exception ex) { setStatus("Không thể điều chỉnh kích thước ảnh xem trước.", true); }
            }
        };
        previewWorker.execute();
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

    private void promptReply(long postId, Map<String, Object> parent, JButton replyButton) {
        long commentId = ((Number) parent.get("id")).longValue();
        String parentBody = String.valueOf(parent.get("body")).replaceAll("\\s+", " ").trim();
        String excerpt = parentBody.length() > 100 ? parentBody.substring(0, 97) + "…" : parentBody;
        String reply = JOptionPane.showInputDialog(this,
                "Đang trả lời " + parent.get("author") + ":\n“" + excerpt + "”\n\nNội dung trả lời");
        if (reply == null || reply.isBlank()) return;
        String body = reply.trim();
        String key = postId + ":" + commentId + ":" + body;
        String requestId = replyRequestIds.computeIfAbsent(key, ignored -> UUID.randomUUID().toString());
        while (replyRequestIds.size() > 256) replyRequestIds.remove(replyRequestIds.keySet().iterator().next());
        Map<String, Object> data = Map.of("postId", postId, "parentId", commentId,
                "body", body, "requestId", requestId);
        replyButton.setEnabled(false);
        setStatus("Đang gửi trả lời…", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception { return call("COMMENT", data); }
            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    replyRequestIds.remove(key);
                    setStatus("Đã gửi trả lời.", false);
                    refreshFeed();
                } catch (Exception ex) {
                    setStatus(message(ex) + " Có thể thử gửi lại.", true);
                } finally {
                    replyButton.setEnabled(true);
                }
            }
        }.execute();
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
        new frmLogin().setVisible(true);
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
        JLabel target = composePage != null && composePage.isShowing() ? composeStatus : status;
        if (target == null) return;
        target.setText(text == null || text.isBlank() ? " " : text);
        target.setForeground(error ? new Color(176, 51, 59) : ForumTheme.MUTED);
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

    private record PreviewSpec(Preview preview, int maxWidth) { }
    private record ScaledPreview(Preview preview, BufferedImage image, int width, int height) { }

    private record CommentNode(Map<String, Object> data, int depth, boolean orphan) { }

    private static final class ClientEndpoint extends Endpoint {
        private final frmClient ui;
        ClientEndpoint(frmClient ui) { this.ui = ui; }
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

