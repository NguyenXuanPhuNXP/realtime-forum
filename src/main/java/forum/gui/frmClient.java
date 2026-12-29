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
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.event.KeyEvent;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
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
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import org.glassfish.tyrus.client.ClientManager;

public class frmClient extends JFrame {
    private static final DateTimeFormatter COMMENT_TIME = DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy");
    private final String host, token, username;
    private final int port;
    private final boolean guest;
    //GEN-BEGIN:variables
    private JPanel rootPanel, topBarPanel, contentPanel, centerColumn, pageStack;
    private JLabel topBarPreview, centerPreview;
    private JTextArea postPreview;
    private JButton accountPreview, feedActionPreview;
    //GEN-END:variables
    private JPanel feedPanel, composePage;
    private JScrollPane feedScroll;
    private JTextArea composer;
    private JLabel composeAttachmentStatus;
    private JTextArea status, loadStatus, composeStatus;
    private JButton publishButton, attachPhotoButton;
    private String imageBase64, imageName;
    private Session ws;
    private final Gson gson = new Gson();
    private final List<Preview> imagePreviews = new ArrayList<>();
    private final Map<CommentRequest, String> commentRequestIds = new LinkedHashMap<>();
    private final Map<Long, CommentComposer> replyEditors = new HashMap<>();
    private final Set<Long> expandedComments = new HashSet<>();
    private final Map<Long, LikeControl> likeControls = new HashMap<>();
    private final Map<Long, CommentThread> commentThreads = new HashMap<>();
    private final Map<Long, Map<Long, Map<?, ?>>> commentsDuringRefresh = new HashMap<>();
    private Timer resizeTimer;
    private Timer feedRefreshTimer;
    private SwingWorker<List<Map<String, Object>>, Void> feedWorker;
    private boolean refreshPending;
    private SwingWorker<List<ScaledPreview>, Void> previewWorker;
    private int previewGeneration;

    public frmClient(String host, int port, String token, String username) {
        this.host = host;
        this.port = port;
        this.token = token;
        this.username = username;
        this.guest = token == null;
        initComponents();
        installRuntimePanels();
        setLocationRelativeTo(null);
        if (!guest) setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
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
        setSize(960, 760);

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
        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setBackground(ForumTheme.CANVAS);
        contentPanel.setBorder(new EmptyBorder(22, 24, 22, 24));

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
        contentPanel.add(centerColumn, BorderLayout.CENTER);
        pageStack.add(contentPanel, BorderLayout.CENTER);
        rootPanel.add(pageStack, BorderLayout.CENTER);
        setContentPane(rootPanel);

        resizeTimer = new Timer(140, e -> {
            updateContentInsets();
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

    private void installRuntimePanels() {
        topBarPanel.removeAll();
        topBarPanel.setPreferredSize(null);
        topBarPanel.add(buildTopBar(), BorderLayout.CENTER);
        centerColumn.removeAll();
        centerColumn.setOpaque(false);
        centerColumn.add(buildCenterColumn(), BorderLayout.CENTER);
        composePage = buildComposePage();
        updateContentInsets();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(ForumTheme.INK);
        bar.setBorder(new EmptyBorder(10, 18, 10, 18));
        JLabel brand = ForumTheme.heading("Realtime Forum", 18f);
        brand.setForeground(Color.WHITE);
        bar.add(brand, BorderLayout.WEST);

        JPanel account = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        account.setOpaque(false);
        JLabel accountName = ForumTheme.muted(guest ? "Khách" : username);
        accountName.setForeground(ForumTheme.ACCENT_SOFT);
        Dimension accountSize = accountName.getPreferredSize();
        accountName.setPreferredSize(new Dimension(Math.min(110, accountSize.width + 8), accountSize.height));
        if (!guest) accountName.setToolTipText(username);
        account.add(accountName);
        JButton session = ForumTheme.softButton(guest ? "Đăng nhập" : "Đăng xuất");
        session.addActionListener(e -> openLogin());
        account.add(session);
        bar.add(account, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildCenterColumn() {
        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel titleRow = new JPanel(new BorderLayout(8, 0));
        titleRow.setOpaque(false);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.add(ForumTheme.heading("Bảng tin", 30f), BorderLayout.CENTER);
        JButton refresh = ForumTheme.softButton("Làm mới");
        refresh.addActionListener(e -> refreshFeed());
        titleRow.add(refresh, BorderLayout.EAST);
        top.add(titleRow);
        top.add(Box.createVerticalStrut(12));
        if (!guest) {
            JPanel composeCard = ForumTheme.card();
            composeCard.setLayout(new BorderLayout(10, 0));
            composeCard.setAlignmentX(Component.LEFT_ALIGNMENT);
            composeCard.add(ForumTheme.avatar(username, 38), BorderLayout.WEST);
            JButton compose = ForumTheme.primaryButton("Soạn bài");
            compose.addActionListener(e -> showComposePage());
            composeCard.add(compose, BorderLayout.CENTER);
            top.add(composeCard);
            top.add(Box.createVerticalStrut(10));
        }
        status = statusArea("Thông báo thao tác");
        loadStatus = statusArea("Trạng thái bảng tin");
        top.add(status);
        top.add(loadStatus);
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
        heading.add(ForumTheme.heading("Soạn bài", 22f), BorderLayout.CENTER);
        page.add(heading, BorderLayout.NORTH);

        JPanel card = ForumTheme.card();
        card.setLayout(new BorderLayout(12, 14));
        composer = new JTextArea(3, 32);
        composer.setLineWrap(true);
        composer.setWrapStyleWord(true);
        composer.setFont(composer.getFont().deriveFont(14f));
        composer.setForeground(ForumTheme.INK);
        composer.setBackground(ForumTheme.CANVAS);
        composer.setBorder(new EmptyBorder(10, 12, 10, 12));
        composer.setToolTipText("Nội dung bài viết; có thể xuống dòng và dùng emoji");
        composer.getAccessibleContext().setAccessibleName("Nội dung bài viết");
        JScrollPane inputScroll = new JScrollPane(composer);
        inputScroll.setBorder(BorderFactory.createLineBorder(ForumTheme.LINE));
        inputScroll.setMinimumSize(new Dimension(0, 150));
        inputScroll.setPreferredSize(new Dimension(680, 260));
        card.add(inputScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(8, 0));
        actions.setOpaque(false);
        attachPhotoButton = ForumTheme.softButton("Đính kèm ảnh");
        composeAttachmentStatus = ForumTheme.muted("");
        actions.add(attachPhotoButton, BorderLayout.WEST);
        actions.add(composeAttachmentStatus, BorderLayout.CENTER);
        publishButton = ForumTheme.primaryButton("Đăng bài");
        actions.add(publishButton, BorderLayout.EAST);
        card.add(actions, BorderLayout.SOUTH);
        page.add(card, BorderLayout.CENTER);
        composeStatus = statusArea("Trạng thái bài viết");
        page.add(composeStatus, BorderLayout.SOUTH);
        attachPhotoButton.addActionListener(e -> chooseImage());
        publishButton.addActionListener(e -> createPost());
        return page;
    }

    private void updateContentInsets() {
        int width = rootPanel.getWidth() > 0 ? rootPanel.getWidth() : getWidth();
        int horizontal = Math.max(width < 600 ? 12 : 24, (width - 920) / 2);
        int vertical = width < 600 ? 12 : 22;
        contentPanel.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        composePage.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
    }

    private void showComposePage() {
        if (guest) { openLogin(); return; }
        composeStatus.setVisible(false);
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
            composeAttachmentStatus.setText(imageName);
            composeAttachmentStatus.setToolTipText(imageName);
        } catch (Exception ex) {
            composeAttachmentStatus.setText(ex.getMessage() == null ? "Không đọc được ảnh." : ex.getMessage());
            composeAttachmentStatus.setToolTipText(composeAttachmentStatus.getText());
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
                    composeAttachmentStatus.setText("");
                    composeAttachmentStatus.setToolTipText(null);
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
        if (feedWorker != null) {
            refreshPending = true;
            return;
        }
        int previousScroll = feedScroll.getVerticalScrollBar().getValue();
        if (feedPanel.getComponentCount() == 0) setStatus(loadStatus, "Đang tải bảng tin…", false);
        feedWorker = new SwingWorker<List<Map<String, Object>>, Void>() {
            @Override protected List<Map<String, Object>> doInBackground() throws Exception {
                Response response = call("LIST", Map.of());
                if (!response.ok) throw new IllegalArgumentException(response.message);
                List<Map<String, Object>> posts = (List<Map<String, Object>>) response.data;
                for (Map<String, Object> post : posts) {
                    long postId = ((Number) post.get("id")).longValue();
                    Response comments = call("COMMENTS", Map.of("postId", postId));
                    Response attachments = call("ATTACHMENTS", Map.of("postId", postId));
                    if (comments.ok) post.put("_comments", comments.data);
                    post.put("_attachments", attachments.ok ? attachments.data : List.of());
                }
                return posts;
            }
            @Override protected void done() {
                try {
                    List<Map<String, Object>> posts = get();
                    render(posts, previousScroll);
                    setStatus(loadStatus, "", false);
                } catch (Exception ex) {
                    setStatus(loadStatus, message(ex), true);
                } finally {
                    commentsDuringRefresh.clear();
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
        Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        previewGeneration++;
        if (previewWorker != null) previewWorker.cancel(true);
        feedPanel.removeAll();
        imagePreviews.clear();
        commentThreads.clear();
        List<Long> visiblePosts = posts.stream().map(post -> ((Number) post.get("id")).longValue()).toList();
        expandedComments.retainAll(visiblePosts);
        replyEditors.values().removeIf(editor -> !visiblePosts.contains(editor.postId));
        likeControls.keySet().retainAll(visiblePosts);
        if (posts.isEmpty()) showEmpty("Chưa có bài viết nào.");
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
            if (focused != null && focused.isShowing() && SwingUtilities.isDescendingFrom(focused, feedPanel)) {
                focused.requestFocusInWindow();
            }
        });
    }

    private void showEmpty(String text) {
        JPanel empty = ForumTheme.card();
        empty.setLayout(new BorderLayout());
        JLabel message = ForumTheme.muted(text);
        empty.add(message, BorderLayout.CENTER);
        empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        empty.setAlignmentX(Component.CENTER_ALIGNMENT);
        feedPanel.add(empty);
    }

    private JPanel postCard(Map<String, Object> post) {
        long id = ((Number) post.get("id")).longValue();
        JPanel card = ForumTheme.card();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setAlignmentX(Component.CENTER_ALIGNMENT);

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
        JLabel created = ForumTheme.muted(String.valueOf(post.get("created")));
        created.setMaximumSize(new Dimension(Integer.MAX_VALUE, created.getPreferredSize().height));
        authorInfo.add(created);
        authorBlock.add(authorInfo, BorderLayout.CENTER);
        head.add(authorBlock, BorderLayout.CENTER);

        JButton options = ForumTheme.softButton("Tùy chọn");
        JPopupMenu postMenu = new JPopupMenu();
        JMenuItem share = new JMenuItem("Sao chép mã bài viết");
        share.addActionListener(e -> copyReference(id));
        postMenu.add(share);
        if (!guest && username.equals(authorName)) {
            JMenuItem delete = new JMenuItem("Xóa bài");
            delete.addActionListener(e -> confirmDeletePost(id));
            postMenu.add(delete);
        }
        options.addActionListener(e -> postMenu.show(options,
                options.getWidth() - postMenu.getPreferredSize().width, options.getHeight()));
        head.add(options, BorderLayout.EAST);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, head);

        JTextArea body = wrappingText(String.valueOf(post.get("body")));
        body.setOpaque(false);
        body.setFont(body.getFont().deriveFont(15f));
        body.setBorder(new EmptyBorder(12, 2, 12, 2));
        body.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, body);
        addAttachments(card, post);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        actions.setOpaque(false);
        LikeControl like = likeControls.computeIfAbsent(id, LikeControl::new);
        CommentThread thread = new CommentThread(id, post);
        commentThreads.put(id, thread);
        double average = ((Number) post.get("average")).doubleValue();
        JButton rate = ForumTheme.softButton(average > 0
                ? "★ " + String.format(Locale.ROOT, "%.1f", average) : "Đánh giá");
        rate.getAccessibleContext().setAccessibleName("Đánh giá bài viết");
        rate.setToolTipText(guest ? "Đăng nhập để đánh giá bài viết." : "Chọn từ 1 đến 5 sao.");
        rate.setEnabled(!guest);
        JPopupMenu stars = new JPopupMenu();
        for (int value = 1; value <= 5; value++) {
            int score = value;
            JMenuItem item = new JMenuItem(value + " sao");
            item.addActionListener(e -> runAction("RATE", Map.of("postId", id, "stars", score), this::refreshFeed));
            stars.add(item);
        }
        rate.addActionListener(e -> stars.show(rate, 0, rate.getHeight()));
        actions.add(like.bind(post));
        actions.add(thread.toggle);
        actions.add(rate);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ForumTheme.LINE), new EmptyBorder(10, 0, 0, 0)));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, actions);

        JPanel discussion = new JPanel(new BorderLayout(0, 8));
        discussion.setOpaque(false);
        discussion.add(thread.list, BorderLayout.CENTER);
        if (!guest) discussion.add(new CommentComposer(id, null, null), BorderLayout.SOUTH);
        discussion.setVisible(expandedComments.contains(id));
        addCardRow(card, discussion);
        thread.toggle.addActionListener(e -> {
            boolean open = !discussion.isVisible();
            if (open) expandedComments.add(id);
            else expandedComments.remove(id);
            discussion.setVisible(open);
            thread.updateToggle();
            card.revalidate();
            card.repaint();
        });
        return card;
    }

    private final class CommentThread {
        private final long postId;
        private final JPanel list = new JPanel();
        private final JButton toggle = ForumTheme.softButton("");
        private final JLabel empty = ForumTheme.muted("Chưa có bình luận.");
        private final Map<Long, Map<?, ?>> comments = new TreeMap<>();
        private final Map<Long, CommentRow> rendered = new HashMap<>();
        private int count;

        CommentThread(long postId, Map<String, Object> post) {
            this.postId = postId;
            list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
            list.setOpaque(false);
            list.setBorder(new EmptyBorder(8, 0, 0, 0));
            empty.setBorder(new EmptyBorder(3, 2, 3, 2));
            list.add(empty);
            if (post.get("_comments") instanceof List<?> snapshot) {
                add(snapshot);
            } else if (post.get("comments") instanceof Number total) {
                count = total.intValue();
            }
            Map<Long, Map<?, ?>> recent = commentsDuringRefresh.get(postId);
            if (recent != null) add(recent.values());
            updateToggle();
        }

        void add(Iterable<?> incoming) {
            int added = 0;
            for (Object item : incoming) {
                if (item instanceof Map<?, ?> comment && comment.get("id") instanceof Number id
                        && comments.putIfAbsent(id.longValue(), comment) == null) added++;
            }
            if (added == 0) return;
            count += added;
            updateToggle();
            updateRows();
        }

        private void updateToggle() {
            String label = "Bình luận (" + count + ")";
            toggle.setText(expandedComments.contains(postId) ? "Ẩn bình luận" : label);
            toggle.setToolTipText(label);
        }

        private void updateRows() {
            list.remove(empty);
            Map<Long, List<CommentNode>> children = new HashMap<>();
            List<CommentNode> roots = new ArrayList<>();
            for (Map<?, ?> comment : comments.values()) {
                if (comment.get("parentId") instanceof Number parentId) {
                    if (comments.containsKey(parentId.longValue())) {
                        children.computeIfAbsent(parentId.longValue(), ignored -> new ArrayList<>())
                                .add(new CommentNode(comment, 0, false));
                    } else {
                        // A soft-deleted parent is absent from the thread; keep its replies visible.
                        roots.add(new CommentNode(comment, 0, true));
                    }
                } else {
                    roots.add(new CommentNode(comment, 0, false));
                }
            }
            Deque<CommentNode> pending = new ArrayDeque<>();
            for (int i = roots.size() - 1; i >= 0; i--) pending.push(roots.get(i));
            int position = 0;
            while (!pending.isEmpty()) {
                CommentNode node = pending.pop();
                Map<?, ?> comment = node.data();
                long id = ((Number) comment.get("id")).longValue();
                Map<?, ?> parent = comment.get("parentId") instanceof Number parentId
                        ? comments.get(parentId.longValue()) : null;
                CommentRow row = rendered.get(id);
                if (row == null || !row.node().equals(node)) {
                    if (row != null) list.remove(row.panel());
                    row = new CommentRow(node, buildCommentRow(comment, parent, node.depth(), node.orphan(), postId));
                    rendered.put(id, row);
                    list.add(row.panel(), position);
                } else if (list.getComponentZOrder(row.panel()) != position) {
                    list.setComponentZOrder(row.panel(), position);
                }
                position++;
                List<CommentNode> replies = children.getOrDefault(id, List.of());
                for (int i = replies.size() - 1; i >= 0; i--) {
                    pending.push(new CommentNode(replies.get(i).data(), node.depth() + 1, false));
                }
            }
            list.revalidate();
            list.repaint();
        }
    }

    private void receiveComments(long postId, Iterable<?> comments) {
        if (feedWorker != null) {
            Map<Long, Map<?, ?>> recent = commentsDuringRefresh.computeIfAbsent(postId, ignored -> new HashMap<>());
            for (Object item : comments) {
                if (item instanceof Map<?, ?> comment && comment.get("id") instanceof Number id) {
                    recent.putIfAbsent(id.longValue(), comment);
                }
            }
        }
        CommentThread thread = commentThreads.get(postId);
        if (thread != null) thread.add(comments);
    }

    private void loadThread(long postId) {
        if (!commentThreads.containsKey(postId) && feedWorker == null) return;
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                return call("COMMENTS", Map.of("postId", postId));
            }

            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    if (response.data instanceof List<?> comments) receiveComments(postId, comments);
                } catch (Exception error) {
                    setStatus(status, message(error), true);
                }
            }
        }.execute();
    }

    private JPanel buildCommentRow(Map<?, ?> commentData, Map<?, ?> parent,
                                   int depth, boolean orphan, long postId) {
        long commentId = ((Number) commentData.get("id")).longValue();
        String author = String.valueOf(commentData.get("author"));
        JPanel row = new JPanel(new BorderLayout(9, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, Math.min(60, depth * 15), 4, 0));
        JPanel avatar = new JPanel(new BorderLayout());
        avatar.setOpaque(false);
        avatar.add(ForumTheme.avatar(author, 30), BorderLayout.NORTH);
        row.add(avatar, BorderLayout.WEST);

        JTextArea text = wrappingText(String.valueOf(commentData.get("body")));
        text.setOpaque(false);
        text.setBorder(new EmptyBorder(0, 0, 0, 0));
        text.setFont(text.getFont().deriveFont(14f));

        JPanel bubbleHeader = new JPanel();
        bubbleHeader.setOpaque(false);
        bubbleHeader.setLayout(new BoxLayout(bubbleHeader, BoxLayout.Y_AXIS));
        JPanel metadata = new JPanel(new BorderLayout(8, 0));
        metadata.setOpaque(false);
        JLabel name = ForumTheme.heading(author, 13f);
        name.setToolTipText(author);
        metadata.add(name, BorderLayout.CENTER);
        String rawDate = String.valueOf(commentData.get("created"));
        JLabel date = ForumTheme.muted(commentTime(rawDate));
        date.setFont(date.getFont().deriveFont(Font.PLAIN, 11f));
        date.setToolTipText(rawDate);
        metadata.add(date, BorderLayout.EAST);
        bubbleHeader.add(metadata);
        if (parent != null || orphan) {
            String context;
            if (parent == null) {
                context = "↳ Đang trả lời bình luận đã bị xóa";
            } else {
                String parentBody = String.valueOf(parent.get("body")).replaceAll("\\s+", " ").trim();
                String excerpt = parentBody.length() > 72 ? parentBody.substring(0, 69) + "…" : parentBody;
                context = "↳ Đang trả lời " + parent.get("author") + ": " + excerpt;
            }
            JTextArea replyContext = wrappingText(context);
            replyContext.setOpaque(false);
            replyContext.setForeground(ForumTheme.MUTED);
            replyContext.setFont(replyContext.getFont().deriveFont(Font.ITALIC, 11f));
            replyContext.setToolTipText(parent == null ? context
                    : "Đang trả lời " + parent.get("author") + ": " + parent.get("body"));
            bubbleHeader.add(replyContext);
        }

        JPanel bubble = ForumTheme.card();
        bubble.setLayout(new BorderLayout(0, 6));
        bubble.setBorder(new EmptyBorder(9, 12, 8, 12));
        bubble.add(bubbleHeader, BorderLayout.NORTH);
        bubble.add(text, BorderLayout.CENTER);
        row.add(bubble, BorderLayout.CENTER);

        if (!guest) {
            JPanel footer = new JPanel(new BorderLayout());
            footer.setOpaque(false);
            JPanel replySlot = new JPanel(new BorderLayout());
            replySlot.setOpaque(false);
            JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
            controls.setOpaque(false);
            JButton replyButton = ForumTheme.textButton("Trả lời");
            replyButton.addActionListener(e -> {
                CommentComposer editor = replyEditors.computeIfAbsent(commentId,
                        id -> new CommentComposer(postId, id, author));
                if (editor.getParent() != replySlot) replySlot.add(editor, BorderLayout.CENTER);
                replySlot.revalidate();
                replySlot.repaint();
                editor.opener = replyButton;
                editor.focusInput();
            });
            controls.add(replyButton);
            if (username.equals(author)) {
                JButton deleteButton = ForumTheme.textButton("Xóa");
                deleteButton.addActionListener(e -> confirmDeleteComment(commentId));
                controls.add(deleteButton);
            }
            footer.add(controls, BorderLayout.NORTH);
            footer.add(replySlot, BorderLayout.CENTER);
            bubble.add(footer, BorderLayout.SOUTH);
            CommentComposer editor = replyEditors.get(commentId);
            if (editor != null) {
                editor.opener = replyButton;
                replySlot.add(editor, BorderLayout.CENTER);
            }
        }
        return row;
    }

    private String commentTime(String raw) {
        try {
            return LocalDateTime.parse(raw.replace(' ', 'T')).format(COMMENT_TIME);
        } catch (DateTimeParseException e) {
            return raw;
        }
    }

    private final class CommentComposer extends JPanel {
        private final long postId;
        private final Long parentId;
        private final JTextField field = new JTextField();
        private final JButton send = ForumTheme.primaryButton("Gửi");
        private final JTextArea feedback = statusArea("Trạng thái gửi bình luận");
        private final JButton cancel;
        private JButton opener;

        CommentComposer(long postId, Long parentId, String author) {
            super(new BorderLayout(0, 6));
            this.postId = postId;
            this.parentId = parentId;
            boolean reply = parentId != null;
            cancel = reply ? ForumTheme.softButton("Hủy") : null;
            setOpaque(false);
            setBorder(new EmptyBorder(8, 0, 2, 0));

            String fieldName = reply ? "Trả lời " + author : "Viết bình luận";
            field.getAccessibleContext().setAccessibleName(fieldName);
            field.setToolTipText(fieldName);
            ForumTheme.styleField(field);
            field.setColumns(reply ? 8 : 16);

            JPanel inputRow = new JPanel(new BorderLayout(8, 0));
            inputRow.setOpaque(false);
            inputRow.add(field, BorderLayout.CENTER);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            buttons.setOpaque(false);
            if (reply) {
                JLabel label = ForumTheme.muted(fieldName);
                label.setLabelFor(field);
                label.setToolTipText(fieldName);
                add(label, BorderLayout.NORTH);
                buttons.add(cancel);
                cancel.addActionListener(e -> dismiss());
                getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                        .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelReply");
                getActionMap().put("cancelReply", new AbstractAction() {
                    @Override public void actionPerformed(ActionEvent e) { dismiss(); }
                });
            } else {
                inputRow.add(ForumTheme.avatar(username, 32), BorderLayout.WEST);
            }
            buttons.add(send);
            inputRow.add(buttons, BorderLayout.EAST);
            add(inputRow, BorderLayout.CENTER);
            add(feedback, BorderLayout.SOUTH);
            send.addActionListener(e -> submit());
            field.addActionListener(e -> submit());
        }

        void focusInput() {
            SwingUtilities.invokeLater(() -> {
                if (!field.isShowing()) return;
                field.requestFocusInWindow();
                field.scrollRectToVisible(new Rectangle(0, 0, field.getWidth(), field.getHeight()));
            });
        }

        private void dismiss() {
            if (!send.isEnabled()) return;
            replyEditors.remove(parentId, this);
            Container slot = getParent();
            if (slot == null) return;
            Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            boolean restoreFocus = focus != null && SwingUtilities.isDescendingFrom(focus, this);
            slot.remove(this);
            slot.revalidate();
            slot.repaint();
            if (restoreFocus && opener != null) opener.requestFocusInWindow();
        }

        private void submit() {
            if (!send.isEnabled()) return;
            String body = field.getText().trim();
            if (body.isEmpty()) {
                setStatus(feedback, parentId == null ? "Hãy nhập bình luận." : "Hãy nhập nội dung trả lời.", true);
                focusInput();
                return;
            }

            CommentRequest key = new CommentRequest(postId, parentId, body);
            String requestId = commentRequestIds.computeIfAbsent(key, ignored -> UUID.randomUUID().toString());
            while (commentRequestIds.size() > 256) {
                commentRequestIds.remove(commentRequestIds.keySet().iterator().next());
            }
            Map<String, Object> data = new HashMap<>(Map.of("postId", postId, "body", body, "requestId", requestId, "includeComment", true));
            if (parentId != null) data.put("parentId", parentId);
            setBusy(true);
            setStatus(feedback, parentId == null ? "Đang gửi bình luận…" : "Đang gửi trả lời…", false);

            new SwingWorker<Response, Void>() {
                @Override protected Response doInBackground() throws Exception { return call("COMMENT", data); }

                @Override protected void done() {
                    setBusy(false);
                    try {
                        Response response = get();
                        if (!response.ok) throw new IllegalArgumentException(response.message);
                        commentRequestIds.remove(key, requestId);
                        if (parentId == null) {
                            field.setText("");
                            setStatus(feedback, "Đã gửi bình luận.", false);
                        } else {
                            dismiss();
                        }
                        if (response.data instanceof Map<?, ?> comment && comment.get("id") instanceof Number) {
                            receiveComments(postId, List.of(comment));
                        } else {
                            loadThread(postId);
                        }
                    } catch (Exception e) {
                        setStatus(feedback, message(e), true);
                    }
                }
            }.execute();
        }

        private void setBusy(boolean busy) {
            send.setEnabled(!busy);
            field.setEditable(!busy);
            if (cancel != null) cancel.setEnabled(!busy);
        }
    }

    private record CommentRequest(long postId, Long parentId, String body) { }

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

    private static JTextArea wrappingText(String content) {
        JTextArea text = new JTextArea(content);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setForeground(ForumTheme.INK);
        text.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { text.revalidate(); }
        });
        return text;
    }

    private static void addCardRow(JPanel card, Component component) {
        if (component instanceof JComponent item) item.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(component);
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
                if ("LIKE".equals(type) && event.get("data") instanceof Map<?, ?> data
                        && data.get("postId") instanceof Number id && data.get("likes") instanceof Number count) {
                    LikeControl control = likeControls.get(id.longValue());
                    if (control != null) control.receiveCount(count.longValue());
                } else if ("COMMENT".equals(type) && event.get("data") instanceof Map<?, ?> data
                        && data.get("postId") instanceof Number id) {
                    if (data.get("created") instanceof String) receiveComments(id.longValue(), List.of(data));
                    else loadThread(id.longValue());
                } else if (Set.of("POST", "RATE", "DELETE_POST", "DELETE_COMMENT").contains(type)) {
                    refreshFeed();
                }
            } catch (Exception ignored) { }
        });
    }

    private void setStatus(String text, boolean error) {
        JTextArea target = composePage != null && composePage.isShowing() ? composeStatus : status;
        setStatus(target, text, error);
    }

    private void setStatus(JTextArea target, String text, boolean error) {
        if (target == null) return;
        ForumTheme.feedback(target, text, error);
        target.setVisible(text != null && !text.isBlank());
    }

    private String message(Exception error) {
        return ForumTheme.requestError(error, "Có lỗi khi kết nối máy chủ.");
    }

    private JTextArea statusArea(String name) {
        JTextArea area = wrappingText("");
        area.setOpaque(false);
        area.setColumns(18);
        area.setRows(2);
        area.setFocusable(false);
        area.setVisible(false);
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        area.setBorder(new EmptyBorder(3, 4, 3, 4));
        area.getAccessibleContext().setAccessibleName(name);
        return area;
    }

    private String number(Object value) { return value instanceof Number number ? String.valueOf(number.intValue()) : String.valueOf(value); }
    private String escape(String value) { return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;"); }

    private final class LikeControl {
        private final long postId;
        private JButton button;
        private boolean liked;
        private long count;
        private boolean pending;
        private boolean togglePending;
        private boolean syncRequested;

        LikeControl(long postId) {
            this.postId = postId;
        }

        JButton bind(Map<String, Object> post) {
            if (!pending) {
                liked = Boolean.TRUE.equals(post.get("liked"));
                count = ((Number) post.get("likes")).longValue();
            }
            button = new JButton();
            restyle();
            updateButton();
            button.addActionListener(e -> {
                togglePending = true;
                if (pending) updateButton();
                else request(true);
            });
            return button;
        }

        void receiveCount(long total) {
            count = total;
            updateButton();
            syncRequested = true;
            if (!pending) request(false);
        }

        private void request(boolean toggle) {
            pending = true;
            if (!toggle) syncRequested = false;
            updateButton();
            new SwingWorker<Response, Void>() {
                @Override protected Response doInBackground() throws Exception {
                    return call(toggle ? "LIKE" : "LIKE_STATE", Map.of("postId", postId));
                }

                @Override protected void done() {
                    if (likeControls.get(postId) != LikeControl.this) return;
                    try {
                        Response response = get();
                        if (!response.ok) throw new IllegalArgumentException(response.message);
                        Map<?, ?> data = (Map<?, ?>) response.data;
                        if (!syncRequested) count = ((Number) data.get("likes")).longValue();
                        boolean selected = data.get("liked") instanceof Boolean value ? value : (toggle ? !liked : liked);
                        if (selected != liked) {
                            liked = selected;
                            restyle();
                        }
                    } catch (Exception error) {
                        if (toggle) setStatus(status, message(error), true);
                    } finally {
                        pending = false;
                        if (toggle) togglePending = false;
                        updateButton();
                        if (togglePending) request(true);
                        else if (syncRequested) request(false);
                    }
                }
            }.execute();
        }

        private void restyle() {
            if (liked) ForumTheme.stylePrimaryButton(button);
            else ForumTheme.styleSoftButton(button);
        }

        private void updateButton() {
            String total = count > 999 ? "999+" : Long.toString(count);
            button.setText((liked ? "Đã thích " : "Thích ") + total);
            button.setEnabled(!guest && !togglePending);
            button.setToolTipText(count + " lượt thích. "
                    + (guest ? "Đăng nhập để thích bài viết." : "Nhấn để thích hoặc bỏ thích."));
        }
    }

    private static final class Preview {
        final long id;
        final JButton button;
        final BufferedImage image;
        Preview(long id, JButton button, BufferedImage image) { this.id = id; this.button = button; this.image = image; }
    }

    private record PreviewSpec(Preview preview, int maxWidth) { }
    private record ScaledPreview(Preview preview, BufferedImage image, int width, int height) { }

    private record CommentNode(Map<?, ?> data, int depth, boolean orphan) { }

    private record CommentRow(CommentNode node, JPanel panel) { }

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

