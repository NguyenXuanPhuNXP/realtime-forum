package forum.gui;

import forum.model.Response;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

final class NotificationInbox extends JDialog {
    @FunctionalInterface
    interface Request {
        Response call(String action, Map<String, Object> data) throws Exception;
    }

    private final Request request;
    private final Runnable countChanged;
    private final LongConsumer openPost;
    private final DefaultListModel<Entry> entries = new DefaultListModel<>();
    private final JList<Entry> list = new JList<>(entries);
    private final JTextArea feedback = new JTextArea(2, 32);
    private final JButton open = ForumTheme.primaryButton("Mở bài viết");
    private final JButton mark = ForumTheme.softButton("Đánh dấu đã đọc");
    private final JButton markAll = ForumTheme.softButton("Đọc tất cả");
    private boolean loading, loadQueued, marking;

    NotificationInbox(JFrame owner, Request request, Runnable countChanged, LongConsumer openPost) {
        super(owner, "Thông báo", false);
        this.request = request;
        this.countChanged = countChanged;
        this.openPost = openPost;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(18, 18, 18, 18));
        root.setBackground(ForumTheme.CANVAS);
        root.add(ForumTheme.heading("Thông báo", 24f), BorderLayout.NORTH);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(32);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> source, Object value,
                    int index, boolean selected, boolean focused) {
                super.getListCellRendererComponent(source, value, index, selected, focused);
                if (value instanceof Entry entry) {
                    setFont(getFont().deriveFont(entry.read() ? Font.PLAIN : Font.BOLD));
                    setToolTipText(entry.toString());
                }
                return this;
            }
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(560, 290));
        root.add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        feedback.setEditable(false);
        feedback.setFocusable(false);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setOpaque(false);
        footer.add(feedback, BorderLayout.NORTH);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.add(markAll);
        actions.add(mark);
        actions.add(open);
        footer.add(actions, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
        list.addListSelectionListener(e -> updateActions());
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && open.isEnabled()) open.doClick();
            }
        });
        mark.addActionListener(e -> markRead(list.getSelectedValue(), false));
        markAll.addActionListener(e -> markRead(null, false));
        open.addActionListener(e -> markRead(list.getSelectedValue(), true));
        getRootPane().setDefaultButton(open);
        updateActions();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
    }

    void reload() {
        if (loading) {
            loadQueued = true;
            return;
        }
        loading = true;
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                return request.call("NOTIFICATIONS", Map.of());
            }

            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    Entry selected = list.getSelectedValue();
                    entries.clear();
                    for (Object row : (List<?>) response.data) {
                        if (row instanceof Map<?, ?> data) {
                            Entry entry = new Entry(((Number) data.get("id")).longValue(),
                                    ((Number) data.get("postId")).longValue(), String.valueOf(data.get("actor")),
                                    String.valueOf(data.get("kind")), String.valueOf(data.get("excerpt")),
                                    Boolean.TRUE.equals(data.get("read")));
                            entries.addElement(entry);
                            if (selected != null && selected.id() == entry.id()) list.setSelectedIndex(entries.size() - 1);
                        }
                    }
                    ForumTheme.feedback(feedback, entries.isEmpty() ? "Chưa có thông báo." : "", false);
                } catch (Exception error) {
                    ForumTheme.feedback(feedback, ForumTheme.requestError(error, "Không tải được thông báo."), true);
                } finally {
                    loading = false;
                    updateActions();
                    if (loadQueued && isShowing()) {
                        loadQueued = false;
                        reload();
                    }
                }
            }
        }.execute();
    }

    private void markRead(Entry entry, boolean navigate) {
        if (entry != null && entry.read() && navigate) {
            dispose();
            openPost.accept(entry.postId());
            return;
        }
        marking = true;
        updateActions();
        Map<String, Object> data = entry == null ? Map.of() : Map.of("id", entry.id());
        new SwingWorker<Response, Void>() {
            @Override protected Response doInBackground() throws Exception {
                return request.call("READ_NOTIFICATIONS", data);
            }

            @Override protected void done() {
                try {
                    Response response = get();
                    if (!response.ok) throw new IllegalArgumentException(response.message);
                    countChanged.run();
                    if (navigate && entry != null) {
                        dispose();
                        openPost.accept(entry.postId());
                    } else {
                        reload();
                    }
                } catch (Exception error) {
                    ForumTheme.feedback(feedback, ForumTheme.requestError(error, "Không cập nhật được thông báo."), true);
                } finally {
                    marking = false;
                    updateActions();
                }
            }
        }.execute();
    }

    private void updateActions() {
        Entry selected = list.getSelectedValue();
        open.setEnabled(!marking && selected != null);
        mark.setEnabled(!marking && selected != null && !selected.read());
        markAll.setEnabled(!marking && !entries.isEmpty());
    }

    private record Entry(long id, long postId, String actor, String kind, String excerpt, boolean read) {
        @Override public String toString() {
            String action = kind.equals("LIKE") ? "đã thích" : "đã bình luận về";
            return (read ? "" : "●  ") + actor + " " + action + " bài #" + postId + " · " + excerpt.replaceAll("\s+", " ");
        }
    }
}
