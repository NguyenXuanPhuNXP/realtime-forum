package forum.gui;

import forum.model.Response;
import forum.network.TcpClient;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.AbstractTableModel;

public class frmAdmin extends JFrame {
    private final String host, token, username;
    private final int port;
    private final List<Section> sections;

    public frmAdmin(String host, int port, String token) {
        this(host, port, token, "Quản trị viên");
    }

    public frmAdmin(String host, int port, String token, String username) {
        this.host = host;
        this.port = port;
        this.token = token;
        this.username = username;
        initComponents();
        sections = List.of(
                new Section(usersTable, usersReload, usersAction, "ADMIN_LIST_USERS", "ADMIN_TOGGLE_USER", "userId",
                        "id", "username", "role", "state", "created_at"),
                new Section(postsTable, postsReload, postsAction, "ADMIN_LIST_POSTS", "DELETE_POST", "id",
                        "id", "username", "body", "state", "created_at"),
                new Section(commentsTable, commentsReload, commentsAction, "ADMIN_LIST_COMMENTS", "DELETE_COMMENT", "id",
                        "id", "post_id", "username", "body", "state", "created_at"),
                new Section(reportsTable, reportsReload, reportsAction, "ADMIN_LIST_REPORTS", "ADMIN_RESOLVE_REPORT", "id",
                        "id", "post_id", "reporter", "reason", "state", "created_at"));
        ForumTheme.stylePrimaryButton(forumButton);
        ForumTheme.styleSoftButton(logoutButton);
        forumButton.addActionListener(e -> openForum());
        logoutButton.addActionListener(e -> {
            new frmLogin().setVisible(true);
            dispose();
        });
        sections.forEach(this::configure);
        tabs.addChangeListener(e -> {
            Section section = activeSection();
            updateSelection(section);
            if (section.busy) showStatus("Đang xử lý…", false);
            else refresh(section);
        });
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(null);
        setExtendedState(getExtendedState() | MAXIMIZED_BOTH);
        refresh(activeSection());
    }

    private void openForum() {
        frmClient forum = new frmClient(host, port, token, username, true);
        forum.returnToAdminOnClose(() -> {
            setVisible(true);
            toFront();
            refresh(activeSection());
        });
        setVisible(false);
        forum.setVisible(true);
    }

    private void configure(Section section) {
        JTable table = section.table;
        String[] columns = java.util.stream.IntStream.range(0, table.getColumnCount())
                .mapToObj(table::getColumnName).toArray(String[]::new);
        table.setModel(new AbstractTableModel() {
            @Override public int getRowCount() { return section.rows.size(); }

            @Override public int getColumnCount() { return columns.length; }

            @Override public String getColumnName(int column) { return columns[column]; }

            @Override public Object getValueAt(int row, int column) {
                return value(section, section.rows.get(row), section.keys.get(column));
            }

            @Override public Class<?> getColumnClass(int column) {
                String key = section.keys.get(column);
                return key.equals("id") || key.equals("post_id") ? Long.class : Object.class;
            }
        });
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        var header = table.getTableHeader();
        header.setForeground(ForumTheme.INK);
        header.setBackground(ForumTheme.ACCENT_SOFT);
        header.setFont(table.getFont().deriveFont(Font.BOLD));
        JScrollPane scroll = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, table);
        scroll.setColumnHeaderView(header);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public java.awt.Component getTableCellRendererComponent(JTable target, Object value,
                    boolean selected, boolean focused, int row, int column) {
                super.getTableCellRendererComponent(target, value, selected, focused, row, column);
                setBackground(selected ? new Color(0xc7dffa)
                        : row % 2 == 0 ? ForumTheme.SURFACE : ForumTheme.CANVAS);
                setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 9));
                return this;
            }
        });
        table.setDefaultRenderer(Long.class, table.getDefaultRenderer(Object.class));
        table.getColumnModel().getColumn(0).setMaxWidth(92);
        for (int column = 0; column < section.keys.size(); column++) {
            String key = section.keys.get(column);
            if (key.equals("body") || key.equals("reason")) {
                table.getColumnModel().getColumn(column).setPreferredWidth(300);
            } else if (key.equals("created_at")) {
                table.getColumnModel().getColumn(column).setPreferredWidth(150);
            }
        }
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateSelection(section);
        });
        ForumTheme.styleSoftButton(section.reload);
        if (section.command.startsWith("DELETE_")) ForumTheme.styleSoftButton(section.action);
        else ForumTheme.stylePrimaryButton(section.action);
        section.reload.addActionListener(e -> refresh(section));
        section.action.addActionListener(e -> applySelection(section));
    }

    private Section activeSection() {
        return sections.get(tabs.getSelectedIndex());
    }

    private Map<?, ?> selectedRow(Section section) {
        int viewRow = section.table.getSelectedRow();
        if (viewRow < 0) return Map.of();
        int modelRow = section.table.convertRowIndexToModel(viewRow);
        return modelRow < section.rows.size() ? section.rows.get(modelRow) : Map.of();
    }

    private void updateSelection(Section section) {
        Map<?, ?> row = selectedRow(section);
        boolean available = switch (section.command) {
            case "DELETE_POST" -> number(row.get("status_id")) == 1;
            case "DELETE_COMMENT" -> !flag(row.get("deleted"));
            case "ADMIN_RESOLVE_REPORT" -> row.get("resolved_at") == null;
            default -> true;
        };
        section.reload.setEnabled(!section.busy);
        section.action.setEnabled(!section.busy && !row.isEmpty() && available);
        if (section.command.equals("ADMIN_TOGGLE_USER")) {
            section.action.setText(!row.isEmpty() && !flag(row.get("active")) ? "Mở khóa tài khoản" : "Khóa tài khoản");
        }
        if (section != activeSection()) return;
        if (row.isEmpty()) {
            details.setText("Chọn một hàng để xem chi tiết.");
        } else {
            details.setText(switch (section.command) {
                case "ADMIN_TOGGLE_USER" -> text(row.get("username")) + " • " + value(section, row, "role")
                        + " • " + value(section, row, "state");
                case "ADMIN_RESOLVE_REPORT" -> "Bài #" + text(row.get("post_id")) + " • " + value(section, row, "state")
                        + "\nLý do: " + text(row.get("reason")) + "\nBài viết: " + text(row.get("body"));
                default -> text(row.get("body"));
            });
        }
        details.setCaretPosition(0);
    }

    private void refresh(Section section) {
        if (section.busy) return;
        section.busy = true;
        updateSelection(section);
        if (section == activeSection()) showStatus("Đang tải danh sách…", false);
        new SwingWorker<List<Map<?, ?>>, Void>() {
            @Override protected List<Map<?, ?>> doInBackground() throws Exception {
                return loadRows(section);
            }

            @Override protected void done() {
                try {
                    display(section, get());
                    if (section == activeSection()) showStatus(section.rows.isEmpty()
                            ? "Chưa có dữ liệu." : section.rows.size() + " mục", false);
                } catch (Exception error) {
                    if (section == activeSection()) showError(error);
                } finally {
                    section.busy = false;
                    updateSelection(section);
                }
            }
        }.execute();
    }

    private void applySelection(Section section) {
        Map<?, ?> row = selectedRow(section);
        if (!section.action.isEnabled() || !(row.get("id") instanceof Number id)) return;
        if (section.command.startsWith("DELETE_") && JOptionPane.showConfirmDialog(this,
                "Bạn muốn xóa mục #" + id.longValue() + "?", "Xác nhận xóa",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        section.busy = true;
        updateSelection(section);
        showStatus("Đang xử lý…", false);
        Map<String, Object> request = section.command.equals("ADMIN_TOGGLE_USER")
                ? Map.of(section.idKey, id.longValue(), "active", !flag(row.get("active")))
                : Map.of(section.idKey, id.longValue());
        new SwingWorker<List<Map<?, ?>>, Void>() {
            private String result;

            @Override protected List<Map<?, ?>> doInBackground() throws Exception {
                Response response = call(section.command, request);
                result = response.data instanceof String feedback ? feedback : response.message;
                return loadRows(section);
            }

            @Override protected void done() {
                try {
                    display(section, get());
                    if (section == activeSection()) showStatus(result, false);
                } catch (Exception error) {
                    if (section == activeSection()) showError(error);
                } finally {
                    section.busy = false;
                    updateSelection(section);
                }
            }
        }.execute();
    }

    private List<Map<?, ?>> loadRows(Section section) throws Exception {
        Object data = call(section.loadCommand, Map.of()).data;
        if (!(data instanceof List<?> rows)) return List.of();
        java.util.ArrayList<Map<?, ?>> records = new java.util.ArrayList<>();
        for (Object item : rows) {
            if (item instanceof Map<?, ?> record) records.add(record);
        }
        return records;
    }

    private void display(Section section, List<Map<?, ?>> rows) {
        long selected = number(selectedRow(section).get("id"));
        section.table.clearSelection();
        section.rows = rows;
        ((AbstractTableModel) section.table.getModel()).fireTableDataChanged();
        for (int i = 0; i < rows.size(); i++) {
            if (number(rows.get(i).get("id")) == selected) {
                int viewIndex = section.table.convertRowIndexToView(i);
                section.table.setRowSelectionInterval(viewIndex, viewIndex);
                break;
            }
        }
    }

    private static Object value(Section section, Map<?, ?> row, String key) {
        return switch (key) {
            case "id", "post_id" -> number(row.get(key));
            case "role" -> number(row.get("role_id")) == 2 ? "Quản trị viên" : "Thành viên";
            case "state" -> switch (section.command) {
                case "ADMIN_TOGGLE_USER" -> flag(row.get("active")) ? "Hoạt động" : "Đã khóa";
                case "DELETE_POST" -> number(row.get("status_id")) == 1 ? "Hiển thị" : "Đã xóa";
                case "DELETE_COMMENT" -> flag(row.get("deleted")) ? "Đã xóa" : "Hiển thị";
                default -> row.get("resolved_at") == null ? "Chờ xử lý" : "Đã xử lý";
            };
            case "created_at" -> text(row.get(key));
            default -> text(row.get(key));
        };
    }

    private static boolean flag(Object value) {
        return Boolean.TRUE.equals(value) || number(value) != 0;
    }

    private static long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0;
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private Response call(String command, Map<String, Object> data) throws Exception {
        try (TcpClient client = new TcpClient(host, port)) {
            Response response = client.call(command, token, data);
            if (!response.ok) throw new IllegalArgumentException(response.message);
            return response;
        }
    }

    private void showStatus(String message, boolean error) {
        status.setForeground(error ? ForumTheme.ERROR : ForumTheme.MUTED);
        status.setText(message);
        status.setToolTipText(message);
    }

    private void showError(Exception error) {
        showStatus(ForumTheme.requestError(error, "Lỗi kết nối với máy chủ."), true);
    }

    private static final class Section {
        final JTable table;
        final JButton reload, action;
        final String loadCommand, command, idKey;
        final List<String> keys;
        List<Map<?, ?>> rows = List.of();
        boolean busy;

        Section(JTable table, JButton reload, JButton action, String loadCommand, String command, String idKey,
                String... keys) {
            this.table = table;
            this.reload = reload;
            this.action = action;
            this.loadCommand = loadCommand;
            this.command = command;
            this.idKey = idKey;
            this.keys = List.of(keys);
        }
    }

    //GEN-BEGIN:initComponents
    private void initComponents() {
        setTitle("Realtime Forum | Quản trị");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        rootPanel = new JPanel();
        header = new JPanel();
        heading = new JLabel();
        navigation = new JPanel();
        forumButton = new JButton();
        logoutButton = new JButton();
        tabs = new JTabbedPane();
        usersPanel = new JPanel();
        usersTools = new JPanel();
        usersReload = new JButton();
        usersAction = new JButton();
        usersScroll = new JScrollPane();
        usersTable = new JTable();
        postsPanel = new JPanel();
        postsTools = new JPanel();
        postsReload = new JButton();
        postsAction = new JButton();
        postsScroll = new JScrollPane();
        postsTable = new JTable();
        commentsPanel = new JPanel();
        commentsTools = new JPanel();
        commentsReload = new JButton();
        commentsAction = new JButton();
        commentsScroll = new JScrollPane();
        commentsTable = new JTable();
        reportsPanel = new JPanel();
        reportsTools = new JPanel();
        reportsReload = new JButton();
        reportsAction = new JButton();
        reportsScroll = new JScrollPane();
        reportsTable = new JTable();
        footer = new JPanel();
        detailsPanel = new JPanel();
        detailsTitle = new JLabel();
        detailsScroll = new JScrollPane();
        details = new JTextArea();
        status = new JLabel();

        rootPanel.setBackground(new Color(0xf1f7ff));
        rootPanel.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        rootPanel.setLayout(new BorderLayout(0, 14));
        rootPanel.add(header, BorderLayout.NORTH);
        rootPanel.add(tabs, BorderLayout.CENTER);
        rootPanel.add(footer, BorderLayout.SOUTH);

        header.setOpaque(false);
        header.setLayout(new BorderLayout(12, 0));
        header.add(heading, BorderLayout.WEST);
        header.add(navigation, BorderLayout.EAST);

        heading.setText("Quản trị diễn đàn");
        heading.setForeground(new Color(0x132c4f));
        heading.setFont(new Font("Dialog", 1, 27));

        navigation.setOpaque(false);
        navigation.setLayout(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        navigation.add(forumButton);
        navigation.add(logoutButton);

        forumButton.setText("Mở bảng tin");
        forumButton.setEnabled(true);
        forumButton.setBackground(new Color(0x1a5bb5));
        forumButton.setForeground(new Color(0xffffff));
        forumButton.setFont(new Font("Dialog", 1, 13));
        forumButton.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        logoutButton.setText("Đăng xuất");
        logoutButton.setEnabled(true);
        logoutButton.setBackground(new Color(0xffffff));
        logoutButton.setForeground(new Color(0x132c4f));
        logoutButton.setFont(new Font("Dialog", 1, 13));
        logoutButton.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        tabs.setBackground(new Color(0xffffff));
        tabs.setForeground(new Color(0x132c4f));
        tabs.setFont(new Font("Dialog", 1, 14));
        tabs.addTab("Tài khoản", usersPanel);
        tabs.addTab("Bài viết", postsPanel);
        tabs.addTab("Bình luận", commentsPanel);
        tabs.addTab("Báo cáo", reportsPanel);

        usersPanel.setBackground(new Color(0xffffff));
        usersPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        usersPanel.setLayout(new BorderLayout(0, 8));
        usersPanel.add(usersTools, BorderLayout.NORTH);
        usersPanel.add(usersScroll, BorderLayout.CENTER);

        usersTools.setOpaque(false);
        usersTools.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        usersTools.add(usersReload);
        usersTools.add(usersAction);

        usersReload.setText("Tải lại");
        usersReload.setEnabled(true);
        usersReload.setBackground(new Color(0xffffff));
        usersReload.setForeground(new Color(0x132c4f));
        usersReload.setFont(new Font("Dialog", 1, 13));
        usersReload.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        usersAction.setText("Khóa tài khoản");
        usersAction.setEnabled(false);
        usersAction.setBackground(new Color(0x1a5bb5));
        usersAction.setForeground(new Color(0xffffff));
        usersAction.setFont(new Font("Dialog", 1, 13));
        usersAction.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        usersScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        usersScroll.setViewportView(usersTable);

        usersTable.setModel(new javax.swing.table.DefaultTableModel(new Object[] { "ID", "Tên tài khoản", "Vai trò", "Trạng thái", "Ngày tạo" }, 0));
        usersTable.setRowHeight(32);
        usersTable.setShowGrid(false);
        usersTable.setForeground(new Color(0x132c4f));
        usersTable.setBackground(new Color(0xffffff));
        usersTable.setSelectionBackground(new Color(0xe2efff));
        usersTable.setSelectionForeground(new Color(0x132c4f));
        usersTable.setFont(new Font("Dialog", 0, 13));

        postsPanel.setBackground(new Color(0xffffff));
        postsPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        postsPanel.setLayout(new BorderLayout(0, 8));
        postsPanel.add(postsTools, BorderLayout.NORTH);
        postsPanel.add(postsScroll, BorderLayout.CENTER);

        postsTools.setOpaque(false);
        postsTools.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        postsTools.add(postsReload);
        postsTools.add(postsAction);

        postsReload.setText("Tải lại");
        postsReload.setEnabled(true);
        postsReload.setBackground(new Color(0xffffff));
        postsReload.setForeground(new Color(0x132c4f));
        postsReload.setFont(new Font("Dialog", 1, 13));
        postsReload.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        postsAction.setText("Xóa bài viết");
        postsAction.setEnabled(false);
        postsAction.setBackground(new Color(0x1a5bb5));
        postsAction.setForeground(new Color(0xffffff));
        postsAction.setFont(new Font("Dialog", 1, 13));
        postsAction.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        postsScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        postsScroll.setViewportView(postsTable);

        postsTable.setModel(new javax.swing.table.DefaultTableModel(new Object[] { "ID", "Tác giả", "Nội dung", "Trạng thái", "Ngày đăng" }, 0));
        postsTable.setRowHeight(32);
        postsTable.setShowGrid(false);
        postsTable.setForeground(new Color(0x132c4f));
        postsTable.setBackground(new Color(0xffffff));
        postsTable.setSelectionBackground(new Color(0xe2efff));
        postsTable.setSelectionForeground(new Color(0x132c4f));
        postsTable.setFont(new Font("Dialog", 0, 13));

        commentsPanel.setBackground(new Color(0xffffff));
        commentsPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        commentsPanel.setLayout(new BorderLayout(0, 8));
        commentsPanel.add(commentsTools, BorderLayout.NORTH);
        commentsPanel.add(commentsScroll, BorderLayout.CENTER);

        commentsTools.setOpaque(false);
        commentsTools.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        commentsTools.add(commentsReload);
        commentsTools.add(commentsAction);

        commentsReload.setText("Tải lại");
        commentsReload.setEnabled(true);
        commentsReload.setBackground(new Color(0xffffff));
        commentsReload.setForeground(new Color(0x132c4f));
        commentsReload.setFont(new Font("Dialog", 1, 13));
        commentsReload.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        commentsAction.setText("Xóa bình luận");
        commentsAction.setEnabled(false);
        commentsAction.setBackground(new Color(0x1a5bb5));
        commentsAction.setForeground(new Color(0xffffff));
        commentsAction.setFont(new Font("Dialog", 1, 13));
        commentsAction.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        commentsScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        commentsScroll.setViewportView(commentsTable);

        commentsTable.setModel(new javax.swing.table.DefaultTableModel(new Object[] { "ID", "Bài viết", "Tác giả", "Nội dung", "Trạng thái", "Ngày gửi" }, 0));
        commentsTable.setRowHeight(32);
        commentsTable.setShowGrid(false);
        commentsTable.setForeground(new Color(0x132c4f));
        commentsTable.setBackground(new Color(0xffffff));
        commentsTable.setSelectionBackground(new Color(0xe2efff));
        commentsTable.setSelectionForeground(new Color(0x132c4f));
        commentsTable.setFont(new Font("Dialog", 0, 13));

        reportsPanel.setBackground(new Color(0xffffff));
        reportsPanel.setBorder(BorderFactory.createEmptyBorder(10, 14, 14, 14));
        reportsPanel.setLayout(new BorderLayout(0, 8));
        reportsPanel.add(reportsTools, BorderLayout.NORTH);
        reportsPanel.add(reportsScroll, BorderLayout.CENTER);

        reportsTools.setOpaque(false);
        reportsTools.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 4));
        reportsTools.add(reportsReload);
        reportsTools.add(reportsAction);

        reportsReload.setText("Tải lại");
        reportsReload.setEnabled(true);
        reportsReload.setBackground(new Color(0xffffff));
        reportsReload.setForeground(new Color(0x132c4f));
        reportsReload.setFont(new Font("Dialog", 1, 13));
        reportsReload.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        reportsAction.setText("Đánh dấu đã xử lý");
        reportsAction.setEnabled(false);
        reportsAction.setBackground(new Color(0x1a5bb5));
        reportsAction.setForeground(new Color(0xffffff));
        reportsAction.setFont(new Font("Dialog", 1, 13));
        reportsAction.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));

        reportsScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        reportsScroll.setViewportView(reportsTable);

        reportsTable.setModel(new javax.swing.table.DefaultTableModel(new Object[] { "ID", "Bài viết", "Người báo cáo", "Lý do", "Trạng thái", "Ngày gửi" }, 0));
        reportsTable.setRowHeight(32);
        reportsTable.setShowGrid(false);
        reportsTable.setForeground(new Color(0x132c4f));
        reportsTable.setBackground(new Color(0xffffff));
        reportsTable.setSelectionBackground(new Color(0xe2efff));
        reportsTable.setSelectionForeground(new Color(0x132c4f));
        reportsTable.setFont(new Font("Dialog", 0, 13));

        footer.setOpaque(false);
        footer.setLayout(new BorderLayout(0, 8));
        footer.add(detailsPanel, BorderLayout.CENTER);
        footer.add(status, BorderLayout.SOUTH);

        detailsPanel.setOpaque(false);
        detailsPanel.setLayout(new BorderLayout(0, 6));
        detailsPanel.add(detailsTitle, BorderLayout.NORTH);
        detailsPanel.add(detailsScroll, BorderLayout.CENTER);

        detailsTitle.setText("Chi tiết hàng đã chọn");
        detailsTitle.setForeground(new Color(0x132c4f));
        detailsTitle.setFont(new Font("Dialog", 1, 13));

        detailsScroll.setBorder(BorderFactory.createLineBorder(new Color(0xcddef3)));
        detailsScroll.setViewportView(details);

        details.setRows(3);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setForeground(new Color(0x132c4f));
        details.setBackground(new Color(0xffffff));
        details.setFont(new Font("Dialog", 0, 13));
        details.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        details.setText("Chọn một hàng để xem chi tiết.");

        status.setText("Chọn một mục để quản lý.");
        status.setForeground(new Color(0x425d7e));
        status.setFont(new Font("Dialog", 0, 13));

        setContentPane(rootPanel);
        setSize(1024, 700);
    }
    //GEN-END:initComponents

    //GEN-BEGIN:variables
    private JPanel rootPanel;
    private JPanel header;
    private JLabel heading;
    private JPanel navigation;
    private JButton forumButton;
    private JButton logoutButton;
    private JTabbedPane tabs;
    private JPanel usersPanel;
    private JPanel usersTools;
    private JButton usersReload;
    private JButton usersAction;
    private JScrollPane usersScroll;
    private JTable usersTable;
    private JPanel postsPanel;
    private JPanel postsTools;
    private JButton postsReload;
    private JButton postsAction;
    private JScrollPane postsScroll;
    private JTable postsTable;
    private JPanel commentsPanel;
    private JPanel commentsTools;
    private JButton commentsReload;
    private JButton commentsAction;
    private JScrollPane commentsScroll;
    private JTable commentsTable;
    private JPanel reportsPanel;
    private JPanel reportsTools;
    private JButton reportsReload;
    private JButton reportsAction;
    private JScrollPane reportsScroll;
    private JTable reportsTable;
    private JPanel footer;
    private JPanel detailsPanel;
    private JLabel detailsTitle;
    private JScrollPane detailsScroll;
    private JTextArea details;
    private JLabel status;
    //GEN-END:variables
}

