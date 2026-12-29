package forum.server;

import forum.database.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.nio.file.Path;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class PostFeatures {
    private static final int SAVED_PAGE_SIZE = 30;

    private PostFeatures() { }

    static List<Map<String, Object>> posts(long viewer, Long postId, Integer savedOffset) throws SQLException {
        String sql = """
                SELECT p.id,u.username,p.body,p.created_at,m.edited_at,m.pinned_at,
                  (SELECT COALESCE(AVG(r.stars),0) FROM ratings r WHERE r.post_id=p.id) average,
                  (SELECT COUNT(*) FROM comments c WHERE c.post_id=p.id AND NOT c.deleted) comments,
                  (SELECT COUNT(*) FROM post_likes l WHERE l.post_id=p.id) likes,
                  EXISTS(SELECT 1 FROM post_likes l WHERE l.post_id=p.id AND l.user_id=?) liked,
                  (SELECT COUNT(*) FROM ratings r WHERE r.post_id=p.id) ratings,
                  COALESCE((SELECT r.stars FROM ratings r WHERE r.post_id=p.id AND r.user_id=?),0) my_stars,
                  p.author_id=? owned,s.post_id IS NOT NULL saved
                FROM posts p JOIN users u ON u.id=p.author_id
                LEFT JOIN post_metadata m ON m.post_id=p.id
                LEFT JOIN saved_posts s ON s.post_id=p.id AND s.user_id=?
                WHERE p.status_id=1
                """;
        if (postId != null) sql += " AND p.id=?";
        else if (savedOffset != null) sql += " AND s.post_id IS NOT NULL ORDER BY s.saved_at DESC,p.id DESC LIMIT ? OFFSET ?";
        else sql += " ORDER BY m.pinned_at DESC,p.created_at DESC,p.id DESC LIMIT 200";

        List<Map<String, Object>> posts = new ArrayList<>();
        try (Connection connection = Database.open(); PreparedStatement query = connection.prepareStatement(sql)) {
            for (int parameter = 1; parameter <= 4; parameter++) query.setLong(parameter, viewer);
            if (postId != null) query.setLong(5, postId);
            else if (savedOffset != null) {
                query.setInt(5, SAVED_PAGE_SIZE + 1);
                query.setInt(6, savedOffset);
            }
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    Map<String, Object> post = new LinkedHashMap<>();
                    post.put("id", rows.getLong("id"));
                    post.put("author", rows.getString("username"));
                    post.put("body", rows.getString("body"));
                    post.put("created", rows.getTimestamp("created_at").toString());
                    post.put("average", rows.getDouble("average"));
                    post.put("comments", rows.getInt("comments"));
                    post.put("likes", rows.getInt("likes"));
                    post.put("liked", rows.getBoolean("liked"));
                    post.put("ratings", rows.getInt("ratings"));
                    post.put("myStars", rows.getInt("my_stars"));
                    post.put("owned", rows.getBoolean("owned"));
                    post.put("saved", rows.getBoolean("saved"));
                    putTime(post, "editedAt", rows.getTimestamp("edited_at"));
                    putTime(post, "pinnedAt", rows.getTimestamp("pinned_at"));
                    posts.add(post);
                }
            }
        }
        return posts;
    }

    static Map<String, Object> savedPage(long user, int offset) throws SQLException {
        if (offset < 0) throw new IllegalArgumentException("Trang đã lưu không hợp lệ.");
        List<Map<String, Object>> posts = posts(user, null, offset);
        boolean more = posts.size() > SAVED_PAGE_SIZE;
        if (more) posts.remove(SAVED_PAGE_SIZE);
        return Map.of("posts", posts, "hasMore", more, "pageSize", SAVED_PAGE_SIZE);
    }

    static ActivePost lockActivePost(Connection connection, long postId) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(
                "SELECT author_id,body FROM posts WHERE id=? AND status_id=1 FOR UPDATE")) {
            query.setLong(1, postId);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) throw new IllegalArgumentException("Bài viết không còn hiển thị.");
                return new ActivePost(row.getLong("author_id"), row.getString("body"));
            }
        }
    }

    static Map<String, Object> edit(long user, long postId, String original, String body,
                                    List<Long> originalFiles, String mediaAction, PostMedia.Upload upload)
            throws SQLException, IOException {
        List<Path> removed = List.of();
        Path stored = null;
        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                ActivePost post = lockActivePost(connection, postId);
                if (post.authorId() != user) throw new IllegalArgumentException("Chỉ tác giả được chỉnh sửa bài viết.");
                List<Map<String, Object>> files = PostMedia.list(connection, postId);
                boolean changeMedia = !mediaAction.equals("KEEP");
                boolean changeBody = !post.body().equals(body);
                if ((changeBody && !post.body().equals(original)) || (changeMedia && !files.stream()
                        .map(file -> ((Number) file.get("id")).longValue()).toList().equals(originalFiles))) {
                    throw new IllegalArgumentException("Bài viết đã thay đổi. Hãy mở lại phần chỉnh sửa.");
                }
                if (body.isBlank() && (changeMedia ? upload == null : files.isEmpty())) {
                    throw new IllegalArgumentException("Hãy nhập nội dung hoặc đính kèm tệp.");
                }
                if (changeMedia) {
                    removed = PostMedia.remove(connection, postId);
                    if (upload != null) {
                        stored = PostMedia.store(upload);
                        PostMedia.insert(connection, postId, null, user, upload, stored);
                    }
                    files = PostMedia.list(connection, postId);
                }
                if (changeBody) {
                    try (PreparedStatement update = connection.prepareStatement("UPDATE posts SET body=? WHERE id=?")) {
                        update.setString(1, body);
                        update.setLong(2, postId);
                        update.executeUpdate();
                    }
                }
                if (changeBody || changeMedia) {
                    try (PreparedStatement stamp = connection.prepareStatement("""
                            INSERT INTO post_metadata(post_id,edited_at) VALUES(?,CURRENT_TIMESTAMP(6))
                            ON DUPLICATE KEY UPDATE edited_at=CURRENT_TIMESTAMP(6)
                            """)) {
                        stamp.setLong(1, postId);
                        stamp.executeUpdate();
                    }
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("postId", postId);
                result.put("body", body);
                result.put("attachments", files);
                putTime(result, "editedAt", metadataTime(connection, postId, false));
                connection.commit();
                removed.forEach(PostMedia::deleteFile);
                return result;
            } catch (SQLException | IOException | RuntimeException error) {
                PostMedia.rollbackUpload(connection, stored, error);
                throw error;
            }
        }
    }

    static Map<String, Object> pin(long postId, boolean pinned) throws SQLException {
        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                lockActivePost(connection, postId);
                if (pinned) {
                    try (PreparedStatement insert = connection.prepareStatement("""
                            INSERT INTO post_metadata(post_id,pinned_at) VALUES(?,CURRENT_TIMESTAMP(6))
                            ON DUPLICATE KEY UPDATE pinned_at=COALESCE(pinned_at,CURRENT_TIMESTAMP(6))
                            """)) {
                        insert.setLong(1, postId);
                        insert.executeUpdate();
                    }
                } else {
                    try (PreparedStatement update = connection.prepareStatement("UPDATE post_metadata SET pinned_at=NULL WHERE post_id=?")) {
                        update.setLong(1, postId);
                        update.executeUpdate();
                    }
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("postId", postId);
                result.put("pinned", pinned);
                if (pinned) putTime(result, "pinnedAt", metadataTime(connection, postId, true));
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    static void save(long user, long postId, boolean saved) throws SQLException {
        try (Connection connection = Database.open()) {
            if (!saved) {
                try (PreparedStatement delete = connection.prepareStatement("DELETE FROM saved_posts WHERE user_id=? AND post_id=?")) {
                    delete.setLong(1, user);
                    delete.setLong(2, postId);
                    delete.executeUpdate();
                }
                return;
            }
            connection.setAutoCommit(false);
            try {
                lockActivePost(connection, postId);
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO saved_posts(user_id,post_id) VALUES(?,?)
                        ON DUPLICATE KEY UPDATE saved_at=saved_at
                        """)) {
                    insert.setLong(1, user);
                    insert.setLong(2, postId);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    static void report(long user, long postId, String reason) throws SQLException {
        try (Connection connection = Database.open()) {
            connection.setAutoCommit(false);
            try {
                lockActivePost(connection, postId);
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO post_reports(post_id,reporter_id,reason) VALUES(?,?,?)
                        ON DUPLICATE KEY UPDATE reason=reason
                        """)) {
                    insert.setLong(1, postId);
                    insert.setLong(2, user);
                    insert.setString(3, reason);
                    insert.executeUpdate();
                }
                connection.commit();
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        }
    }

    static void resolveReport(long admin, long id) throws SQLException {
        try (Connection connection = Database.open(); PreparedStatement update = connection.prepareStatement("""
                UPDATE post_reports SET resolved_at=CURRENT_TIMESTAMP(6),resolved_by=? WHERE id=? AND resolved_at IS NULL
                """)) {
            update.setLong(1, admin);
            update.setLong(2, id);
            if (update.executeUpdate() == 0) throw new IllegalArgumentException("Báo cáo đã được xử lý hoặc không tồn tại.");
        }
    }

    static void notifyActivity(Connection connection, long recipient, long actor, long postId, Long commentId)
            throws SQLException {
        if (recipient == actor) return;
        try (PreparedStatement insert = connection.prepareStatement("""
                INSERT INTO notifications(recipient_id,actor_id,post_id,comment_id,kind,target_id) VALUES(?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE read_at=read_at
                """)) {
            insert.setLong(1, recipient);
            insert.setLong(2, actor);
            insert.setLong(3, postId);
            insert.setObject(4, commentId, java.sql.Types.BIGINT);
            insert.setString(5, commentId == null ? "LIKE" : "COMMENT");
            insert.setLong(6, commentId == null ? postId : commentId);
            insert.executeUpdate();
        }
    }

    static int unread(long user) throws SQLException {
        try (Connection connection = Database.open(); PreparedStatement query = connection.prepareStatement(
                "SELECT COUNT(*) FROM notifications WHERE recipient_id=? AND read_at IS NULL")) {
            query.setLong(1, user);
            try (ResultSet row = query.executeQuery()) {
                row.next();
                return row.getInt(1);
            }
        }
    }

    static List<Map<String, Object>> notifications(long user) throws SQLException {
        List<Map<String, Object>> notifications = new ArrayList<>();
        try (Connection connection = Database.open(); PreparedStatement query = connection.prepareStatement("""
                SELECT n.id,u.username,n.post_id,n.kind,n.created_at,n.read_at,LEFT(p.body,90) excerpt
                FROM notifications n JOIN users u ON u.id=n.actor_id JOIN posts p ON p.id=n.post_id
                WHERE n.recipient_id=? ORDER BY n.id DESC LIMIT 100
                """)) {
            query.setLong(1, user);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) notifications.add(Map.of(
                        "id", rows.getLong("id"), "actor", rows.getString("username"), "postId", rows.getLong("post_id"),
                        "kind", rows.getString("kind"), "created", rows.getTimestamp("created_at").toString(),
                        "read", rows.getTimestamp("read_at") != null, "excerpt", rows.getString("excerpt")));
            }
        }
        return notifications;
    }

    static void markRead(long user, Long id) throws SQLException {
        String sql = "UPDATE notifications SET read_at=CURRENT_TIMESTAMP(6) WHERE recipient_id=? AND read_at IS NULL";
        if (id != null) sql += " AND id=?";
        try (Connection connection = Database.open(); PreparedStatement update = connection.prepareStatement(sql)) {
            update.setLong(1, user);
            if (id != null) update.setLong(2, id);
            update.executeUpdate();
        }
    }

    private static Timestamp metadataTime(Connection connection, long postId, boolean pin) throws SQLException {
        String sql = pin ? "SELECT pinned_at FROM post_metadata WHERE post_id=?" : "SELECT edited_at FROM post_metadata WHERE post_id=?";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, postId);
            try (ResultSet row = query.executeQuery()) {
                return row.next() ? row.getTimestamp(1) : null;
            }
        }
    }

    private static void putTime(Map<String, Object> data, String key, Timestamp time) {
        if (time != null) data.put(key, time.toString());
    }

    record ActivePost(long authorId, String body) { }
}
