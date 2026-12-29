package forum.gui;

import com.google.gson.Gson;
import forum.model.Response;
import forum.network.TcpClient;
import jakarta.websocket.ClientEndpointConfig;
import jakarta.websocket.Endpoint;
import jakarta.websocket.EndpointConfig;
import jakarta.websocket.Session;
import java.awt.BorderLayout;
import java.awt.CardLayout;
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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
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
import java.util.function.Consumer;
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
import javax.swing.ScrollPaneConstants;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.glassfish.tyrus.client.ClientManager;

public class frmClient extends JFrame {
    private static final DateTimeFormatter COMMENT_TIME = DateTimeFormatter.ofPattern("HH:mm · dd/MM/yyyy");
    private final String host, token, username;
    private final int port;
    private final boolean guest, admin;
    //GEN-BEGIN:variables
    private JPanel rootPanel;
    private JPanel topBarPanel;
    private JLabel brandLabel;
    private JPanel accountPanel;
    private JLabel accountName;
    private JButton sessionButton;
    private JPanel pageStack;
    private JPanel contentPanel;
    private JPanel feedHeader;
    private JPanel feedToolbar;
    private JPanel feedNavigation;
    private JLabel feedTitle;
    private JButton savedButton;
    private JButton notificationsButton;
    private JPanel feedExtras;
    private JPanel composeShortcut;
    private JLabel composeAvatar;
    private JButton composeButton;
    private JPanel feedFeedback;
    private JTextArea status;
    private JTextArea loadStatus;
    private JScrollPane feedScroll;
    private JPanel feedViewport;
    private JPanel composePage;
    private JPanel composeHeading;
    private JButton backButton;
    private JLabel composeTitle;
    private JPanel editorCard;
    private JScrollPane editorScroll;
    private JTextArea composer;
    private JPanel composePreview;
    private JPanel composeActions;
    private JButton attachPhotoButton;
    private JPanel mediaControls;
    private JButton removeMediaButton;
    private JLabel composeAttachmentStatus;
    private JButton publishButton;
    private JTextArea composeStatus;
    //GEN-END:variables
    private JPanel feedPanel;
    private Path draftMedia, editMedia;
    private List<?> originalMedia = List.of();
    private boolean removeEditMedia;
    private Runnable returnToAdmin;
    private Session ws;
    private final Gson gson = new Gson();
    private final List<Preview> imagePreviews = new ArrayList<>();
    private final Map<CommentRequest, String> commentRequestIds = new LinkedHashMap<>();
    private final Map<Long, CommentComposer> replyEditors = new HashMap<>();
    private final Set<Long> expandedComments = new HashSet<>();
    private final Map<Long, LikeControl> likeControls = new HashMap<>();
    private final Map<Long, RatingControl> ratingControls = new HashMap<>();
    private final Map<Long, CommentThread> commentThreads = new HashMap<>();
    private final Map<Long, Map<Long, Map<?, ?>>> commentsDuringRefresh = new HashMap<>();
    private final Map<Long, PostView> postViews = new LinkedHashMap<>();
    private final Map<Long, Map<String, Object>> postsDuringRefresh = new HashMap<>();
    private Timer resizeTimer;
    private Timer feedRefreshTimer;
    private SwingWorker<LoadedFeed, Void> feedWorker;
    private boolean refreshPending;
    private SwingWorker<List<ScaledPreview>, Void> previewWorker;
    private int previewGeneration;
    private FeedSelection feedSelection = new FeedSelection(FeedMode.ALL, 0, 0);
    private final JPanel savedPagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final JButton previousSaved = ForumTheme.softButton("Trang trước");
    private final JButton nextSaved = ForumTheme.softButton("Trang sau");
    private int savedPageSize = 30;
    private boolean savedHasMore;
    private Long editingPost;
    private String originalPostBody;
    private String newPostDraft;
    private Timer notificationPoll, notificationDebounce;
    private boolean notificationCountPending, notificationCountDirty;
    private NotificationInbox notificationInbox;

    public frmClient(String host, int port, String token, String username) {
        this(host, port, token, username, false);
    }

    public frmClient(String host, int port, String token, String username, boolean admin) {
        this.host = host;
        this.port = port;
        this.token = token;
        this.username = username;
        this.guest = token == null;
        this.admin = !guest && admin;
        initComponents();
        installRuntimePanels();
        setLocationRelativeTo(null);
        if (!guest) setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                closeEvents();
                if (notificationPoll != null) notificationPoll.stop();
                if (notificationDebounce != null) notificationDebounce.stop();
                if (notificationInbox != null) notificationInbox.dispose();
                if (returnToAdmin != null) returnToAdmin.run();
                SwingUtilities.invokeLater(VideoPlayerDialog::exitIfLastWindowClosed);
            }
        });
        connectEvents();
        refreshFeed();
    }

    void returnToAdminOnClose(Runnable action) {
        returnToAdmin = action;
        sessionButton.setText("Về quản trị");
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        rootPanel = new JPanel();
        topBarPanel = new JPanel();
        brandLabel = new JLabel();
        accountPanel = new JPanel();
        accountName = new JLabel();
        sessionButton = new JButton();
        pageStack = new JPanel();
        contentPanel = new JPanel();
        feedHeader = new JPanel();
        feedToolbar = new JPanel();
        feedNavigation = new JPanel();
        feedTitle = new JLabel();
        savedButton = new JButton();
        notificationsButton = new JButton();
        feedExtras = new JPanel();
        composeShortcut = new JPanel();
        composeAvatar = new JLabel();
        composeButton = new JButton();
        feedFeedback = new JPanel();
        status = new JTextArea();
        loadStatus = new JTextArea();
        feedScroll = new JScrollPane();
        feedViewport = new JPanel();
        composePage = new JPanel();
        composeHeading = new JPanel();
        backButton = new JButton();
        composeTitle = new JLabel();
        editorCard = new JPanel();
        editorScroll = new JScrollPane();
        composer = new JTextArea();
        composePreview = new JPanel();
        composeActions = new JPanel();
        attachPhotoButton = new JButton();
        mediaControls = new JPanel();
        removeMediaButton = new JButton();
        composeAttachmentStatus = new JLabel();
        publishButton = new JButton();
        composeStatus = new JTextArea();

        setTitle("Realtime Forum | Bảng tin");
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(420, 480));

        composeStatus.setRows(2);
        composeStatus.setColumns(18);
        composeStatus.setLineWrap(true);
        composeStatus.setWrapStyleWord(true);
        composeStatus.setOpaque(false);
        composeStatus.setEditable(false);
        composeStatus.setFocusable(false);
        composeStatus.setVisible(false);
        composeStatus.setForeground(new Color(0x425d7e));
        composeStatus.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));

        publishButton.setText("Đăng bài");
        publishButton.setBackground(new Color(0x1a5bb5));
        publishButton.setForeground(new Color(0xffffff));
        publishButton.setFont(new Font("Dialog", Font.BOLD, 13));
        publishButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x1a5bb5), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        composeAttachmentStatus.setText("");
        composeAttachmentStatus.setForeground(new Color(0x425d7e));
        composeAttachmentStatus.setFont(new Font("Dialog", Font.PLAIN, 13));

        attachPhotoButton.setText("Ảnh / video");
        attachPhotoButton.setBackground(new Color(0xffffff));
        attachPhotoButton.setForeground(new Color(0x132c4f));
        attachPhotoButton.setFont(new Font("Dialog", Font.BOLD, 13));
        attachPhotoButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        composeActions.setOpaque(false);
        composeActions.setLayout(new BorderLayout(8, 0));
        composeActions.add(attachPhotoButton, BorderLayout.WEST);
        mediaControls.setOpaque(false);
        mediaControls.setLayout(new BorderLayout(6, 0));
        removeMediaButton.setText("Gỡ tệp");
        mediaControls.add(removeMediaButton, BorderLayout.WEST);
        mediaControls.add(composeAttachmentStatus, BorderLayout.CENTER);
        composeActions.add(mediaControls, BorderLayout.CENTER);
        composeActions.add(publishButton, BorderLayout.EAST);

        composer.setRows(3);
        composer.setColumns(32);
        composer.setLineWrap(true);
        composer.setWrapStyleWord(true);
        composer.setBackground(new Color(0xf1f7ff));
        composer.setForeground(new Color(0x132c4f));
        composer.setFont(new Font("Dialog", Font.PLAIN, 14));
        composer.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        editorScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, false));
        editorScroll.setMinimumSize(new Dimension(0, 150));
        editorScroll.setPreferredSize(new Dimension(680, 260));
        editorScroll.setViewportView(composer);

        editorCard.setBackground(new Color(0xffffff));
        editorCard.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(15, 17, 15, 17)));
        editorCard.setLayout(new BorderLayout(0, 14));
        composePreview.setOpaque(false);
        composePreview.setLayout(new java.awt.GridLayout(1, 0, 10, 0));
        composePreview.setPreferredSize(new Dimension(0, 172));
        editorCard.add(composePreview, BorderLayout.NORTH);
        editorCard.add(editorScroll, BorderLayout.CENTER);
        editorCard.add(composeActions, BorderLayout.SOUTH);

        composeTitle.setText("Soạn bài");
        composeTitle.setForeground(new Color(0x132c4f));
        composeTitle.setFont(new Font("Dialog", Font.BOLD, 22));

        backButton.setText("←  Quay lại bảng tin");
        backButton.setBackground(new Color(0xffffff));
        backButton.setForeground(new Color(0x132c4f));
        backButton.setFont(new Font("Dialog", Font.BOLD, 13));
        backButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        composeHeading.setOpaque(false);
        composeHeading.setLayout(new BorderLayout(12, 0));
        composeHeading.add(backButton, BorderLayout.WEST);
        composeHeading.add(composeTitle, BorderLayout.CENTER);

        composePage.setBackground(new Color(0xf1f7ff));
        composePage.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        composePage.setLayout(new BorderLayout(0, 14));
        composePage.add(composeHeading, BorderLayout.NORTH);
        composePage.add(editorCard, BorderLayout.CENTER);
        composePage.add(composeStatus, BorderLayout.SOUTH);

        feedViewport.setBackground(new Color(0xf1f7ff));
        feedViewport.setLayout(new BorderLayout(0, 0));

        feedScroll.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        feedScroll.setBackground(new Color(0xf1f7ff));
        feedScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        feedScroll.setViewportView(feedViewport);

        loadStatus.setRows(2);
        loadStatus.setColumns(18);
        loadStatus.setLineWrap(true);
        loadStatus.setWrapStyleWord(true);
        loadStatus.setOpaque(false);
        loadStatus.setEditable(false);
        loadStatus.setFocusable(false);
        loadStatus.setVisible(false);
        loadStatus.setForeground(new Color(0x425d7e));
        loadStatus.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));

        status.setRows(2);
        status.setColumns(18);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setOpaque(false);
        status.setEditable(false);
        status.setFocusable(false);
        status.setVisible(false);
        status.setForeground(new Color(0x425d7e));
        status.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));

        feedFeedback.setOpaque(false);
        feedFeedback.setLayout(new BorderLayout(0, 0));
        feedFeedback.add(status, BorderLayout.NORTH);
        feedFeedback.add(loadStatus, BorderLayout.SOUTH);

        composeButton.setText("Soạn bài");
        composeButton.setBackground(new Color(0x1a5bb5));
        composeButton.setForeground(new Color(0xffffff));
        composeButton.setFont(new Font("Dialog", Font.BOLD, 13));
        composeButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0x1a5bb5), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        composeAvatar.setText("K");
        composeAvatar.setForeground(new Color(0x124289));
        composeAvatar.setFont(new Font("Dialog", Font.BOLD, 13));
        composeAvatar.setBackground(new Color(0xe2efff));
        composeAvatar.setOpaque(true);
        composeAvatar.setHorizontalAlignment(0);
        composeAvatar.setPreferredSize(new Dimension(38, 38));

        composeShortcut.setBackground(new Color(0xffffff));
        composeShortcut.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(15, 17, 15, 17)));
        composeShortcut.setLayout(new BorderLayout(10, 0));
        composeShortcut.add(composeAvatar, BorderLayout.WEST);
        composeShortcut.add(composeButton, BorderLayout.CENTER);

        feedExtras.setOpaque(false);
        feedExtras.setLayout(new BorderLayout(0, 6));
        feedExtras.add(composeShortcut, BorderLayout.NORTH);
        feedExtras.add(feedFeedback, BorderLayout.CENTER);

        feedTitle.setText("Bảng tin");
        feedTitle.setForeground(new Color(0x132c4f));
        feedTitle.setFont(new Font("Dialog", Font.BOLD, 30));

        feedHeader.setOpaque(false);
        feedHeader.setLayout(new BorderLayout(0, 12));
        savedButton.setText("Đã lưu");
        notificationsButton.setText("Thông báo");
        savedButton.setBackground(new Color(0xffffff));
        savedButton.setForeground(new Color(0x132c4f));
        savedButton.setFont(new Font("Dialog", Font.BOLD, 13));
        savedButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        notificationsButton.setBackground(new Color(0xffffff));
        notificationsButton.setForeground(new Color(0x132c4f));
        notificationsButton.setFont(new Font("Dialog", Font.BOLD, 13));
        notificationsButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        feedNavigation.setOpaque(false);
        feedNavigation.setLayout(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        feedNavigation.add(savedButton);
        feedNavigation.add(notificationsButton);
        feedToolbar.setOpaque(false);
        feedToolbar.setLayout(new BorderLayout(8, 0));
        feedToolbar.add(feedTitle, BorderLayout.CENTER);
        feedToolbar.add(feedNavigation, BorderLayout.EAST);
        feedHeader.add(feedToolbar, BorderLayout.NORTH);
        feedHeader.add(feedExtras, BorderLayout.CENTER);

        contentPanel.setBackground(new Color(0xf1f7ff));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        contentPanel.setLayout(new BorderLayout(0, 14));
        contentPanel.add(feedHeader, BorderLayout.NORTH);
        contentPanel.add(feedScroll, BorderLayout.CENTER);

        pageStack.setBackground(new Color(0xf1f7ff));
        pageStack.setLayout(new CardLayout(0, 0));
        pageStack.add(contentPanel, "feed");
        pageStack.add(composePage, "compose");

        sessionButton.setText("Đăng xuất");
        sessionButton.setBackground(new Color(0xffffff));
        sessionButton.setForeground(new Color(0x132c4f));
        sessionButton.setFont(new Font("Dialog", Font.BOLD, 13));
        sessionButton.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(0xcddef3), 1, true), BorderFactory.createEmptyBorder(9, 12, 9, 12)));

        accountName.setText("Tài khoản");
        accountName.setForeground(new Color(0xe2efff));
        accountName.setFont(new Font("Dialog", Font.PLAIN, 13));

        accountPanel.setOpaque(false);
        accountPanel.setLayout(new FlowLayout(2, 8, 0));
        accountPanel.add(accountName);
        accountPanel.add(sessionButton);

        brandLabel.setText("Realtime Forum");
        brandLabel.setForeground(new Color(0xffffff));
        brandLabel.setFont(new Font("Dialog", Font.BOLD, 18));

        topBarPanel.setBackground(new Color(0x132c4f));
        topBarPanel.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        topBarPanel.setLayout(new BorderLayout(10, 0));
        topBarPanel.add(brandLabel, BorderLayout.WEST);
        topBarPanel.add(accountPanel, BorderLayout.EAST);

        rootPanel.setBackground(new Color(0xf1f7ff));
        rootPanel.setLayout(new BorderLayout(0, 0));
        rootPanel.add(topBarPanel, BorderLayout.NORTH);
        rootPanel.add(pageStack, BorderLayout.CENTER);

        getContentPane().add(rootPanel, BorderLayout.CENTER);
        pack();
    }
    //GEN-END:initComponents

    private void installRuntimePanels() {
        setSize(960, 760);
        accountName.setText(guest ? "Khách" : username);
        Dimension accountSize = accountName.getPreferredSize();
        accountName.setPreferredSize(new Dimension(Math.min(110, accountSize.width + 8), accountSize.height));
        if (!guest) accountName.setToolTipText(username);
        sessionButton.setText(guest ? "Đăng nhập" : "Đăng xuất");
        sessionButton.addActionListener(e -> {
            if (returnToAdmin != null) dispose();
            else openLogin();
        });
        composeShortcut.setVisible(!guest);
        composeAvatar.setText(ForumTheme.initials(username));
        composeButton.addActionListener(e -> showComposePage());
        backButton.addActionListener(e -> {
            finishEditing();
            showFeedPage();
        });
        attachPhotoButton.addActionListener(e -> chooseMedia());
        ForumTheme.styleSoftButton(removeMediaButton);
        removeMediaButton.setVisible(false);
        removeMediaButton.addActionListener(e -> removeMedia());
        updateMediaSelection();
        publishButton.addActionListener(e -> createPost());
        savedButton.setVisible(!guest);
        notificationsButton.setVisible(!guest);
        savedButton.addActionListener(e -> selectFeed(feedSelection.mode() == FeedMode.ALL
                ? new FeedSelection(FeedMode.SAVED, 0, 0) : new FeedSelection(FeedMode.ALL, 0, 0)));
        notificationsButton.addActionListener(e -> openNotifications());
        savedPagination.setOpaque(false);
        savedPagination.add(previousSaved);
        savedPagination.add(nextSaved);
        savedPagination.setVisible(false);
        contentPanel.add(savedPagination, BorderLayout.SOUTH);
        previousSaved.addActionListener(e -> selectFeed(new FeedSelection(FeedMode.SAVED,
                Math.max(0, feedSelection.offset() - savedPageSize), 0)));
        nextSaved.addActionListener(e -> selectFeed(new FeedSelection(FeedMode.SAVED,
                feedSelection.offset() + savedPageSize, 0)));
        if (!guest) {
            notificationDebounce = new Timer(350, e -> refreshNotificationCount());
            notificationDebounce.setRepeats(false);
            notificationPoll = new Timer(30_000, e -> refreshNotificationCount());
            notificationPoll.setInitialDelay(600);
            notificationPoll.start();
        }

        status.getAccessibleContext().setAccessibleName("Thông báo thao tác");
        loadStatus.getAccessibleContext().setAccessibleName("Trạng thái bảng tin");
        composeStatus.getAccessibleContext().setAccessibleName("Trạng thái bài viết");
        composer.getAccessibleContext().setAccessibleName("Nội dung bài viết");

        feedPanel = new FeedPanel();
        feedPanel.setOpaque(false);
        feedPanel.setLayout(new BoxLayout(feedPanel, BoxLayout.Y_AXIS));
        feedScroll.setViewportView(feedPanel);
        feedScroll.getViewport().setOpaque(false);
        feedScroll.getVerticalScrollBar().setUnitIncrement(20);
        feedScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) { schedulePreviewFit(); }
        });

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
        showFeedPage();
        updateContentInsets();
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
        ((CardLayout) pageStack.getLayout()).show(pageStack, "compose");
        SwingUtilities.invokeLater(() -> composer.requestFocusInWindow());
    }

    private void showFeedPage() {
        ((CardLayout) pageStack.getLayout()).show(pageStack, "feed");
    }

    private void selectFeed(FeedSelection selection) {
        if (!backButton.isEnabled()) return;
        finishEditing();
        feedSelection = selection;
        feedTitle.setText(switch (selection.mode()) {
            case ALL -> "Bảng tin";
            case SAVED -> "Bài đã lưu";
            case SINGLE -> "Bài #" + selection.postId();
        });
        savedButton.setText(selection.mode() == FeedMode.ALL ? "Đã lưu" : "Bảng tin");
        composeShortcut.setVisible(!guest && selection.mode() == FeedMode.ALL);
        savedPagination.setVisible(false);
        showFeedPage();
        feedScroll.getVerticalScrollBar().setValue(0);
        refreshFeed();
    }

    private void beginEditing(long id, String body, List<?> attachments) {
        editingPost = id;
        originalPostBody = body;
        newPostDraft = composer.getText();
        composer.setText(body);
        composeTitle.setText("Chỉnh sửa bài");
        publishButton.setText("Lưu thay đổi");
        originalMedia = attachments;
        editMedia = null;
        removeEditMedia = false;
        updateMediaSelection();
        showComposePage();
    }

    private void finishEditing() {
        if (editingPost == null) return;
        composer.setText(newPostDraft);
        editingPost = null;
        originalPostBody = null;
        newPostDraft = null;
        composeTitle.setText("Soạn bài");
        publishButton.setText("Đăng bài");
        originalMedia = List.of();
        editMedia = null;
        removeEditMedia = false;
        updateMediaSelection();
    }

    private Response call(String command, Map<String, Object> data) throws Exception {
        try (TcpClient client = new TcpClient(host, port)) {
            return client.call(command, token, data);
        }
    }

    private void chooseMedia() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Chọn ảnh hoặc video MP4 (tối đa 5 MiB)");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("Ảnh JPEG, PNG, GIF và video MP4", "jpg", "jpeg", "png", "gif", "mp4"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            Path file = chooser.getSelectedFile().toPath();
            long size = Files.size(file);
            if (size == 0 || size > 5 * 1024 * 1024) throw new IllegalArgumentException("Tệp phải có dữ liệu và tối đa 5 MiB.");
            if (editingPost == null) draftMedia = file;
            else {
                editMedia = file;
                removeEditMedia = false;
            }
            updateMediaSelection();
            setStatus(composeStatus, "", false);
        } catch (Exception ex) {
            setStatus(composeStatus, message(ex), true);
        }
    }

    private void removeMedia() {
        if (editingPost == null) draftMedia = null;
        else if (editMedia != null) editMedia = null;
        else removeEditMedia = !removeEditMedia;
        updateMediaSelection();
    }

    private void updateMediaSelection() {
        boolean editing = editingPost != null;
        Path file = editing ? editMedia : draftMedia;
        boolean hasOriginal = editing && !originalMedia.isEmpty();
        String label = "";
        if (file != null) label = file.getFileName().toString();
        else if (hasOriginal && removeEditMedia) label = "Sẽ gỡ tệp khi lưu";
        else if (hasOriginal) {
            label = originalMedia.size() == 1 && originalMedia.get(0) instanceof Map<?, ?> entry
                    ? String.valueOf(entry.get("name")) : originalMedia.size() + " tệp hiện tại";
        }
        attachPhotoButton.setText(file != null || hasOriginal ? "Thay tệp" : "Ảnh / video");
        removeMediaButton.setText(removeEditMedia ? "Hoàn tác" : file != null && hasOriginal ? "Bỏ chọn" : "Gỡ tệp");
        removeMediaButton.setVisible(file != null || hasOriginal);
        composeAttachmentStatus.setText(label);
        composeAttachmentStatus.setToolTipText(label.isEmpty() ? null : label);
        updateComposePreview(file);
    }

    private void updateComposePreview(Path replacement) {
        composePreview.removeAll();
        String currentTitle = removeEditMedia ? "Sẽ gỡ khi lưu"
                : replacement != null ? "Sẽ thay khi lưu" : "Tệp hiện tại";
        for (Object item : originalMedia) {
            if (item instanceof Map<?, ?> file && file.get("id") instanceof Number id) {
                String name = String.valueOf(file.get("name"));
                addComposePreview(currentTitle, name, "video/mp4".equals(file.get("mime")), id.longValue(), null);
            }
        }
        if (replacement != null) {
            String name = replacement.getFileName().toString();
            addComposePreview(editingPost == null ? "Tệp đính kèm" : "Tệp mới", name,
                    name.toLowerCase(Locale.ROOT).endsWith(".mp4"), null, replacement);
        }
        composePreview.setVisible(composePreview.getComponentCount() > 0);
        composePreview.revalidate();
        composePreview.repaint();
    }

    private void addComposePreview(String title, String name, boolean video, Long id, Path path) {
        JPanel preview = ForumTheme.card();
        preview.setLayout(new BorderLayout(0, 5));
        preview.setBorder(new EmptyBorder(8, 10, 8, 10));
        preview.add(ForumTheme.heading(title, 13f), BorderLayout.NORTH);
        JLabel filename = ForumTheme.muted(name);
        filename.setToolTipText(name);
        preview.add(filename, BorderLayout.SOUTH);
        JButton open = ForumTheme.softButton(video ? "▶  Phát video" : "Đang tải ảnh…");
        open.getAccessibleContext().setAccessibleName((video ? "Phát video " : "Xem ảnh ") + name);
        preview.add(open, BorderLayout.CENTER);
        composePreview.add(preview);

        if (video) {
            open.addActionListener(e -> openVideo(id, path, open, composeStatus));
            return;
        }
        open.setEnabled(false);
        new SwingWorker<ComposeImage, Void>() {
            @Override protected ComposeImage doInBackground() throws Exception {
                try (var stream = path == null ? new ByteArrayInputStream(downloadAttachment(id, "imageBase64"))
                        : Files.newInputStream(path);
                     var input = new javax.imageio.stream.MemoryCacheImageInputStream(stream)) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) throw new IllegalArgumentException("Tệp ảnh không hợp lệ.");
                    var reader = readers.next();
                    try {
                        reader.setInput(input, true, true);
                        int step = Math.max(1, (int) Math.ceil(Math.max(reader.getWidth(0), reader.getHeight(0)) / 1400.0));
                        var params = reader.getDefaultReadParam();
                        params.setSourceSubsampling(step, step, 0, 0);
                        BufferedImage image = reader.read(0, params);
                        return new ComposeImage(image, scaleImage(image, 144, 90));
                    } finally {
                        reader.dispose();
                    }
                }
            }

            @Override protected void done() {
                if (!SwingUtilities.isDescendingFrom(open, composePreview)) return;
                try {
                    ComposeImage images = get();
                    open.setText("");
                    open.setIcon(new ImageIcon(images.thumbnail()));
                    open.setEnabled(true);
                    open.addActionListener(e -> showImage(images.zoom(), name));
                } catch (Exception error) {
                    open.setText("Không xem được ảnh");
                    open.setToolTipText(message(error));
                }
            }
        }.execute();
    }

    private record ComposeImage(BufferedImage zoom, BufferedImage thumbnail) { }

    private void createPost() {
        boolean editing = editingPost != null;
        Path media = editing ? editMedia : draftMedia;
        if (composer.getText().isBlank() && media == null && (!editing || removeEditMedia || originalMedia.isEmpty())) {
            setStatus("Nhập nội dung hoặc chọn ảnh, video.", true);
            return;
        }
        Map<String, Object> postData = new HashMap<>();
        postData.put("body", composer.getText());
        if (editing) {
            postData.put("postId", editingPost);
            postData.put("originalBody", originalPostBody);
            postData.put("mediaAction", media != null ? "REPLACE" : removeEditMedia ? "REMOVE" : "KEEP");
            postData.put("originalAttachments", originalMedia.stream()
                    .map(file -> ((Map<?, ?>) file).get("id")).toList());
        }

        composer.setEnabled(false);
        attachPhotoButton.setEnabled(false);
        removeMediaButton.setEnabled(false);
        publishButton.setEnabled(false);
        backButton.setEnabled(false);
        setStatus(editing ? "Đang lưu thay đổi…" : "Đang đăng bài…", false);
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                if (media != null) {
                    byte[] bytes;
                    try (var input = Files.newInputStream(media)) {
                        bytes = input.readNBytes(5 * 1024 * 1024 + 1);
                    }
                    if (bytes.length == 0 || bytes.length > 5 * 1024 * 1024) {
                        throw new IllegalArgumentException("Tệp phải có dữ liệu và tối đa 5 MiB.");
                    }
                    postData.put("mediaBase64", Base64.getEncoder().encodeToString(bytes));
                    postData.put("originalName", media.getFileName().toString());
                }
                return call(editing ? "EDIT_POST" : "POST", postData);
            }
            @Override protected void done() {
                composer.setEnabled(true);
                attachPhotoButton.setEnabled(true);
                removeMediaButton.setEnabled(true);
                publishButton.setEnabled(true);
                backButton.setEnabled(true);
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    if (editing) {
                        if (response.data instanceof Map<?, ?> changed) applyPostEdit(changed);
                        finishEditing();
                        showFeedPage();
                        setStatus("Đã lưu thay đổi.", false);
                        return;
                    }
                    composer.setText("");
                    draftMedia = null;
                    updateMediaSelection();
                    if (feedSelection.mode() != FeedMode.ALL) selectFeed(new FeedSelection(FeedMode.ALL, 0, 0));
                    else {
                        showFeedPage();
                        feedScroll.getVerticalScrollBar().setValue(0);
                        refreshFeed();
                    }
                    setStatus("Bài viết đã được đăng.", false);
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
        FeedSelection requested = feedSelection;
        if (feedPanel.getComponentCount() == 0 || feedSelection.mode() != FeedMode.ALL) {
            setStatus(loadStatus, "Đang tải bài viết…", false);
        }
        feedWorker = new SwingWorker<>() {
            @Override protected LoadedFeed doInBackground() throws Exception {
                Response response = switch (requested.mode()) {
                    case ALL -> call("LIST", Map.of());
                    case SAVED -> call("LIST_SAVED", Map.of("offset", requested.offset()));
                    case SINGLE -> call("GET_POST", Map.of("postId", requested.postId()));
                };
                if (!response.ok) throw new IllegalArgumentException(response.message);
                Map<?, ?> page = requested.mode() == FeedMode.SAVED ? (Map<?, ?>) response.data : Map.of();
                List<Map<String, Object>> posts = (List<Map<String, Object>>)
                        (requested.mode() == FeedMode.SAVED ? page.get("posts") : response.data);
                for (Map<String, Object> post : posts) {
                    long postId = ((Number) post.get("id")).longValue();
                    Response comments = call("COMMENTS", Map.of("postId", postId));
                    Response attachments = call("ATTACHMENTS", Map.of("postId", postId));
                    if (comments.ok) post.put("_comments", comments.data);
                    post.put("_attachments", attachments.ok ? attachments.data : List.of());
                }
                return new LoadedFeed(posts, Boolean.TRUE.equals(page.get("hasMore")),
                        page.get("pageSize") instanceof Number size ? size.intValue() : 30);
            }
            @Override protected void done() {
                try {
                    LoadedFeed result = get();
                    if (feedSelection.equals(requested)) {
                        savedHasMore = result.hasMore();
                        savedPageSize = result.pageSize();
                        if (requested.mode() == FeedMode.SAVED && requested.offset() > 0 && result.posts().isEmpty()) {
                            selectFeed(new FeedSelection(FeedMode.SAVED, Math.max(0, requested.offset() - savedPageSize), 0));
                        } else {
                            render(result.posts(), previousScroll);
                            setStatus(loadStatus, "", false);
                        }
                    }
                } catch (Exception ex) {
                    if (feedSelection.equals(requested)) setStatus(loadStatus, message(ex), true);
                } finally {
                    commentsDuringRefresh.clear();
                    postsDuringRefresh.clear();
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
        postViews.clear();
        List<Long> visiblePosts = posts.stream().map(post -> ((Number) post.get("id")).longValue()).toList();
        expandedComments.retainAll(visiblePosts);
        replyEditors.values().removeIf(editor -> !visiblePosts.contains(editor.postId));
        likeControls.keySet().retainAll(visiblePosts);
        ratingControls.keySet().retainAll(visiblePosts);
        if (posts.isEmpty()) showEmpty(switch (feedSelection.mode()) {
            case ALL -> "Chưa có bài viết nào.";
            case SAVED -> "Chưa có bài viết đã lưu.";
            case SINGLE -> "Bài viết không còn hiển thị.";
        });
        for (Map<String, Object> snapshot : posts) {
            Map<String, Object> post = new LinkedHashMap<>(snapshot);
            Map<String, Object> changes = postsDuringRefresh.get(((Number) post.get("id")).longValue());
            if (changes != null) post.putAll(changes);
            JPanel card = postCard(post);
            card.setAlignmentX(Component.CENTER_ALIGNMENT);
            feedPanel.add(card);
        }
        reorderPinnedPosts();
        savedPagination.setVisible(feedSelection.mode() == FeedMode.SAVED
                && (feedSelection.offset() > 0 || savedHasMore));
        previousSaved.setEnabled(feedSelection.offset() > 0);
        nextSaved.setEnabled(savedHasMore);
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
        JLabel markers = ForumTheme.muted("");
        markers.setForeground(ForumTheme.ACCENT_DARK);
        authorInfo.add(markers);
        authorBlock.add(authorInfo, BorderLayout.CENTER);
        head.add(authorBlock, BorderLayout.CENTER);

        JButton options = ForumTheme.softButton("Tùy chọn");
        JPopupMenu postMenu = new JPopupMenu();
        JMenuItem share = new JMenuItem("Sao chép mã bài viết");
        share.addActionListener(e -> copyReference(id));
        postMenu.add(share);
        JMenuItem save = new JMenuItem();
        JMenuItem pin = new JMenuItem();
        if (!guest) {
            save.addActionListener(e -> {
                boolean saved = !Boolean.TRUE.equals(post.get("saved"));
                runAction("SAVE_POST", Map.of("postId", id, "saved", saved), response -> {
                    updatePost(id, Map.of("saved", saved));
                    if (!saved && feedSelection.mode() == FeedMode.SAVED) refreshFeed();
                    setStatus(saved ? "Đã lưu bài viết." : "Đã bỏ lưu bài viết.", false);
                });
            });
            postMenu.add(save);
            JMenuItem report = new JMenuItem("Báo cáo bài viết");
            report.addActionListener(e -> reportPost(id));
            postMenu.add(report);
            boolean owned = post.containsKey("owned") ? Boolean.TRUE.equals(post.get("owned")) : username.equals(authorName);
            if (owned) {
                JMenuItem edit = new JMenuItem("Chỉnh sửa bài viết");
                edit.addActionListener(e -> beginEditing(id, String.valueOf(post.get("body")), mediaFiles(post)));
                postMenu.add(edit);
            }
            if (admin) {
                pin.addActionListener(e -> runAction("PIN_POST",
                        Map.of("postId", id, "pinned", !hasTime(post, "pinnedAt")), response -> {
                            if (response.data instanceof Map<?, ?> changed) applyPostPin(changed);
                            boolean pinned = response.data instanceof Map<?, ?> data && Boolean.TRUE.equals(data.get("pinned"));
                            setStatus(pinned ? "Đã ghim bài viết." : "Đã bỏ ghim bài viết.", false);
                        }));
                postMenu.add(pin);
            }
            if (owned || admin) {
                JMenuItem delete = new JMenuItem("Xóa bài");
                delete.addActionListener(e -> confirmDeletePost(id));
                postMenu.add(delete);
            }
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
        JPanel media = new JPanel();
        media.setLayout(new BoxLayout(media, BoxLayout.Y_AXIS));
        media.setOpaque(false);
        addCardRow(card, media);
        addAttachments(media, post);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        actions.setOpaque(false);
        LikeControl like = likeControls.computeIfAbsent(id, LikeControl::new);
        CommentThread thread = new CommentThread(id, post);
        commentThreads.put(id, thread);
        RatingControl rating = ratingControls.computeIfAbsent(id, RatingControl::new);
        rating.bind(post);
        actions.add(like.bind(post));
        actions.add(thread.toggle);
        actions.add(rating.button);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ForumTheme.LINE), new EmptyBorder(10, 0, 0, 0)));
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCardRow(card, actions);
        if (!guest) addCardRow(card, rating.panel);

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
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(0, 0, 14, 0));
        row.add(card, BorderLayout.CENTER);
        PostView view = new PostView(post, row, body, markers, save, pin, media);
        postViews.put(id, view);
        updatePostMarkers(view);
        return row;
    }

    private boolean hasTime(Map<String, Object> post, String key) {
        return post.get(key) instanceof String time && !time.isBlank();
    }

    private void updatePostMarkers(PostView view) {
        boolean pinned = hasTime(view.post(), "pinnedAt");
        boolean edited = hasTime(view.post(), "editedAt");
        view.markers().setText(pinned ? (edited ? "Đã ghim · Đã chỉnh sửa" : "Đã ghim") : "Đã chỉnh sửa");
        view.markers().setVisible(pinned || edited);
        view.save().setText(Boolean.TRUE.equals(view.post().get("saved")) ? "Bỏ lưu bài viết" : "Lưu bài viết");
        view.pin().setText(pinned ? "Bỏ ghim bài viết" : "Ghim bài viết");
    }

    private void updatePost(long id, Map<String, Object> changes) {
        if (feedWorker != null) postsDuringRefresh.computeIfAbsent(id, ignored -> new HashMap<>()).putAll(changes);
        PostView view = postViews.get(id);
        if (view == null) return;
        List<?> oldMedia = mediaFiles(view.post());
        view.post().putAll(changes);
        if (changes.get("body") instanceof String body && !body.equals(view.body().getText())) view.body().setText(body);
        if (!oldMedia.equals(mediaFiles(view.post()))) addAttachments(view.media(), view.post());
        updatePostMarkers(view);
    }

    private void applyPostEdit(Map<?, ?> data) {
        if (data.get("postId") instanceof Number id && data.get("body") instanceof String body) {
            Map<String, Object> changes = new HashMap<>();
            changes.put("body", body);
            if (data.get("editedAt") instanceof String time) changes.put("editedAt", time);
            if (data.get("attachments") instanceof List<?> files) changes.put("_attachments", files);
            updatePost(id.longValue(), changes);
        }
    }

    private void applyPostPin(Map<?, ?> data) {
        if (!(data.get("postId") instanceof Number id)) return;
        String time = data.get("pinnedAt") instanceof String pinnedAt ? pinnedAt : "";
        updatePost(id.longValue(), Map.of("pinnedAt", time));
        if (feedSelection.mode() != FeedMode.ALL) return;
        if (!time.isEmpty() && !postViews.containsKey(id.longValue())) refreshFeed();
        else reorderPinnedPosts();
    }

    private void reorderPinnedPosts() {
        if (feedSelection.mode() != FeedMode.ALL) return;
        Comparator<PostView> order = Comparator
                .comparing((PostView view) -> String.valueOf(view.post().getOrDefault("pinnedAt", "")))
                .thenComparing(view -> String.valueOf(view.post().get("created")))
                .thenComparingLong(view -> ((Number) view.post().get("id")).longValue()).reversed();
        List<PostView> ordered = postViews.values().stream().sorted(order).toList();
        for (int i = 0; i < ordered.size(); i++) {
            JPanel row = ordered.get(i).row();
            if (feedPanel.getComponentZOrder(row) != i) feedPanel.setComponentZOrder(row, i);
        }
        feedPanel.revalidate();
        feedPanel.repaint();
    }

    private void reportPost(long id) {
        JTextArea reason = new JTextArea(4, 28);
        reason.setLineWrap(true);
        reason.setWrapStyleWord(true);
        reason.getAccessibleContext().setAccessibleName("Lý do báo cáo");
        JComponent[] form = { new JLabel("Lý do báo cáo bài #" + id), new JScrollPane(reason) };
        while (JOptionPane.showConfirmDialog(this, form, "Báo cáo bài viết", JOptionPane.OK_CANCEL_OPTION)
                == JOptionPane.OK_OPTION) {
            String text = reason.getText().trim();
            if (!text.isEmpty() && text.length() <= 500) {
                runAction("REPORT_POST", Map.of("postId", id, "reason", text), () -> { });
                return;
            }
            JOptionPane.showMessageDialog(this, "Lý do báo cáo cần từ 1 đến 500 ký tự.");
        }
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

    private List<?> mediaFiles(Map<String, Object> post) {
        return post.get("_attachments") instanceof List<?> files ? files : List.of();
    }

    private void addAttachments(JPanel card, Map<String, Object> post) {
        imagePreviews.removeIf(preview -> preview.button.getParent() == card);
        card.removeAll();
        for (Object item : mediaFiles(post)) {
            Map<String, Object> file = (Map<String, Object>) item;
            long id = ((Number) file.get("id")).longValue();
            if ("video/mp4".equals(file.get("mime"))) {
                JButton play = ForumTheme.softButton("▶  Phát video");
                play.setToolTipText(String.valueOf(file.get("name")));
                play.addActionListener(e -> openVideo(id, null, play, status));
                addCardRow(card, play);
                addCardRow(card, Box.createVerticalStrut(5));
                continue;
            }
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
        card.revalidate();
        card.repaint();
    }

    private byte[] downloadAttachment(long id, String payload) throws Exception {
        Response response = call("GET_ATTACHMENT", Map.of("id", id));
        if (!response.ok) throw new IllegalArgumentException(response.message);
        if (!(response.data instanceof Map<?, ?> data) || !(data.get(payload) instanceof String encoded)
                || ("mediaBase64".equals(payload) && !"video/mp4".equals(data.get("mime")))) {
            throw new IllegalArgumentException("Tệp đính kèm không hợp lệ.");
        }
        return Base64.getDecoder().decode(encoded);
    }

    private void openVideo(Long id, Path local, JButton button, JTextArea feedback) {
        button.setEnabled(false);
        new SwingWorker<Path, Void>() {
            @Override protected Path doInBackground() throws Exception {
                if (local != null) return local;
                byte[] bytes = downloadAttachment(id, "mediaBase64");
                Path file = Files.createTempFile("forum-video-", ".mp4");
                try {
                    Files.write(file, bytes);
                    return file;
                } catch (java.io.IOException error) {
                    VideoPlayerDialog.deleteTemporary(file);
                    throw error;
                }
            }

            @Override protected void done() {
                Path file = null;
                try {
                    file = get();
                    if (isDisplayable() && SwingUtilities.isDescendingFrom(button, rootPanel)) {
                        VideoPlayerDialog.play(frmClient.this, file, local == null);
                        file = null;
                    }
                } catch (Exception | LinkageError error) {
                    if (SwingUtilities.isDescendingFrom(button, rootPanel)) {
                        setStatus(feedback, "Không mở được video. " + message(error), true);
                    }
                } finally {
                    button.setEnabled(true);
                    if (file != null && local == null) VideoPlayerDialog.deleteTemporary(file);
                }
            }
        }.execute();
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
                return ImageIO.read(new ByteArrayInputStream(downloadAttachment(id, "imageBase64")));
            }
            @Override protected void done() {
                if (target.getParent() == null || !SwingUtilities.isDescendingFrom(target, feedPanel)) return;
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
        if (imagePreviews.isEmpty()) return;
        int generation = ++previewGeneration;
        if (previewWorker != null) previewWorker.cancel(true);
        List<PreviewSpec> specs = new ArrayList<>();
        for (Preview preview : imagePreviews) {
            int cardWidth = preview.button.getParent() == null ? feedScroll.getWidth() : preview.button.getParent().getWidth();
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
            showImage(preview.image, "Ảnh đính kèm");
            return;
        }
        setStatus("Ảnh đính kèm chưa tải xong.", false);
    }

    private static BufferedImage scaleImage(BufferedImage source, int maxWidth, int maxHeight) {
        double scale = Math.min(1.0, Math.min((double) maxWidth / source.getWidth(), (double) maxHeight / source.getHeight()));
        if (scale == 1.0) return source;
        BufferedImage image = new BufferedImage(Math.max(1, (int) (source.getWidth() * scale)),
                Math.max(1, (int) (source.getHeight() * scale)), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.drawImage(source, 0, 0, image.getWidth(), image.getHeight(), null);
        graphics.dispose();
        return image;
    }

    private void showImage(BufferedImage source, String title) {
        Rectangle screen = getGraphicsConfiguration().getBounds();
        BufferedImage image = scaleImage(source, Math.min(1100, screen.width - 120), Math.min(760, screen.height - 160));
        JScrollPane pane = new JScrollPane(new JLabel(new ImageIcon(image)));
        pane.setPreferredSize(new Dimension(Math.max(280, image.getWidth() + 24), Math.max(160, image.getHeight() + 24)));
        JOptionPane.showMessageDialog(this, pane, title, JOptionPane.PLAIN_MESSAGE);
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
        runAction(command, data, response -> success.run());
    }

    private void runAction(String command, Map<String, Object> data, Consumer<Response> success) {
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception { return call(command, data); }
            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    setStatus(response.data instanceof String message ? message : "Đã cập nhật.", false);
                    success.accept(response);
                } catch (Exception ex) { setStatus(message(ex), true); }
            }
        }.execute();
    }

    private void openNotifications() {
        if (notificationInbox == null || !notificationInbox.isDisplayable()) {
            notificationInbox = new NotificationInbox(this, this::call, this::refreshNotificationCount,
                    postId -> selectFeed(new FeedSelection(FeedMode.SINGLE, 0, postId)));
        }
        notificationInbox.setVisible(true);
        notificationInbox.toFront();
        notificationInbox.reload();
        refreshNotificationCount();
    }

    private void refreshNotificationCount() {
        if (notificationPoll == null || !notificationPoll.isRunning()) return;
        if (notificationCountPending) {
            notificationCountDirty = true;
            return;
        }
        notificationCountPending = true;
        if (notificationInbox != null && notificationInbox.isShowing()) notificationInbox.reload();
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                return call("UNREAD_NOTIFICATIONS", Map.of());
            }

            @Override protected void done() {
                try {
                    Response response = get();
                    if (response.ok && response.data instanceof Number count) {
                        long unread = count.longValue();
                        notificationsButton.setText(unread > 0 ? "Thông báo (" + (unread > 99 ? "99+" : unread) + ")" : "Thông báo");
                        notificationsButton.setToolTipText(unread + " thông báo chưa đọc");
                    }
                } catch (Exception ignored) {
                    // A periodic check will retry without interrupting the feed.
                } finally {
                    notificationCountPending = false;
                    if (notificationCountDirty) {
                        notificationCountDirty = false;
                        refreshNotificationCount();
                    }
                }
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
                    if (notificationDebounce != null) notificationDebounce.restart();
                } else if ("COMMENT".equals(type) && event.get("data") instanceof Map<?, ?> data
                        && data.get("postId") instanceof Number id) {
                    if (data.get("created") instanceof String) receiveComments(id.longValue(), List.of(data));
                    else loadThread(id.longValue());
                    if (notificationDebounce != null) notificationDebounce.restart();
                } else if ("POST_EDITED".equals(type) && event.get("data") instanceof Map<?, ?> data) {
                    applyPostEdit(data);
                } else if ("POST_PINNED".equals(type) && event.get("data") instanceof Map<?, ?> data) {
                    applyPostPin(data);
                } else if ("RATE".equals(type) && event.get("data") instanceof Map<?, ?> data
                        && data.get("postId") instanceof Number id) {
                    RatingControl control = ratingControls.get(id.longValue());
                    if (control != null) control.receiveSummary(data);
                } else if (Set.of("POST", "DELETE_POST", "DELETE_COMMENT").contains(type)) {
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

    private String message(Throwable error) {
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

    private enum FeedMode { ALL, SAVED, SINGLE }

    private record FeedSelection(FeedMode mode, int offset, long postId) { }

    private record LoadedFeed(List<Map<String, Object>> posts, boolean hasMore, int pageSize) { }

    private record PostView(Map<String, Object> post, JPanel row, JTextArea body, JLabel markers,
                            JMenuItem save, JMenuItem pin, JPanel media) { }

    private final class RatingControl {
        private final long postId;
        private final JButton button = ForumTheme.softButton("Đánh giá");
        private final JPanel panel = new JPanel(new BorderLayout(0, 4));
        private final JLabel selection = ForumTheme.muted("");
        private final JTextArea feedback = statusArea("Lỗi đánh giá");
        private final List<JButton> stars = new ArrayList<>();
        private double average;
        private long ratings = -1;
        private int myStars;
        private int requestedStars;
        private boolean pending;
        private boolean syncRequested;

        RatingControl(long postId) {
            this.postId = postId;
            button.getAccessibleContext().setAccessibleName("Đánh giá bài viết");
            button.setEnabled(!guest);
            panel.setBackground(ForumTheme.CANVAS);
            panel.setBorder(new EmptyBorder(8, 10, 8, 10));
            panel.setVisible(false);

            JPanel choices = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            choices.setOpaque(false);
            for (int score = 1; score <= 5; score++) {
                int value = score;
                JButton star = ForumTheme.softButton("☆");
                star.setFont(star.getFont().deriveFont(Font.PLAIN, 21f));
                star.setBorder(new EmptyBorder(2, 7, 2, 7));
                star.setPreferredSize(new Dimension(35, 32));
                star.setToolTipText(value + " sao");
                star.getAccessibleContext().setAccessibleName(value + " sao");
                star.addMouseListener(new MouseAdapter() {
                    @Override public void mouseEntered(MouseEvent e) {
                        if (star.isEnabled()) showStars(value);
                    }

                    @Override public void mouseExited(MouseEvent e) {
                        showStars(requestedStars == 0 ? myStars : requestedStars);
                    }
                });
                star.addActionListener(e -> {
                    if (requestedStars != 0) return;
                    requestedStars = value;
                    setStatus(feedback, "", false);
                    updateView();
                    if (!pending) request(value);
                });
                stars.add(star);
                choices.add(star);
            }
            panel.add(selection, BorderLayout.NORTH);
            panel.add(choices, BorderLayout.CENTER);
            panel.add(feedback, BorderLayout.SOUTH);
            button.addActionListener(e -> {
                panel.setVisible(!panel.isVisible());
                if (panel.isVisible()) stars.get(Math.max(0, myStars - 1)).requestFocusInWindow();
            });
        }

        void bind(Map<String, Object> post) {
            if (!pending) {
                readSummary(post);
                if (post.get("myStars") instanceof Number score) myStars = score.intValue();
            }
            updateView();
        }

        void receiveSummary(Map<?, ?> data) {
            readSummary(data);
            updateView();
            syncRequested = true;
            if (!pending) request(0);
        }

        private void readSummary(Map<?, ?> data) {
            if (data.get("average") instanceof Number score) average = score.doubleValue();
            if (data.get("ratings") instanceof Number total) ratings = total.longValue();
        }

        private void request(int score) {
            boolean saving = score != 0;
            pending = true;
            if (!saving) syncRequested = false;
            new SwingWorker<Response, Void>() {
                @Override protected Response doInBackground() throws Exception {
                    return saving ? call("RATE", Map.of("postId", postId, "stars", score, "includeRating", true))
                            : call("RATE_STATE", Map.of("postId", postId));
                }

                @Override protected void done() {
                    if (ratingControls.get(postId) != RatingControl.this) return;
                    try {
                        Response response = get();
                        if (!response.ok) throw new IllegalArgumentException(response.message);
                        if (response.data instanceof Map<?, ?> data) {
                            if (!syncRequested) readSummary(data);
                            if (data.get("myStars") instanceof Number saved) myStars = saved.intValue();
                        } else if (saving) {
                            myStars = score;
                        }
                        if (saving && panel.isVisible()) {
                            Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                            panel.setVisible(false);
                            if (focused != null && panel.isAncestorOf(focused)) button.requestFocusInWindow();
                        }
                    } catch (Exception error) {
                        if (saving) setStatus(feedback, message(error), true);
                    } finally {
                        pending = false;
                        if (saving) requestedStars = 0;
                        updateView();
                        if (requestedStars != 0) request(requestedStars);
                        else if (syncRequested) request(0);
                    }
                }
            }.execute();
        }

        private void updateView() {
            String score = String.format(Locale.ROOT, "%.1f", average);
            button.setText(average > 0 ? "★ " + score : "Đánh giá");
            String summary = average > 0 ? score + "/5" : "Chưa có đánh giá";
            if (ratings > 0) summary += " · " + ratings + " lượt";
            button.setToolTipText(summary + (guest ? " · Đăng nhập để đánh giá" : ""));
            selection.setText(requestedStars != 0 ? "Đang lưu đánh giá…"
                    : myStars > 0 ? "Bạn đã đánh giá " + myStars + "/5 sao" : "Chọn số sao để đánh giá");
            stars.forEach(star -> star.setEnabled(requestedStars == 0));
            showStars(requestedStars == 0 ? myStars : requestedStars);
        }

        private void showStars(int selected) {
            for (int i = 0; i < stars.size(); i++) {
                JButton star = stars.get(i);
                boolean filled = i < selected;
                star.setText(filled ? "★" : "☆");
                star.setForeground(filled ? ForumTheme.ACCENT_DARK : ForumTheme.MUTED);
            }
        }
    }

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

