package forum.server;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;

final class PostMedia {
    private static final int MAX_BYTES = 5 * 1024 * 1024;

    private PostMedia() { }

    static Upload prepare(Map<String, Object> data, boolean allowVideo) throws IOException {
        Object encoded = data.get("mediaBase64");
        if (encoded == null) encoded = data.get("imageBase64");
        if (encoded == null) return null;
        if (!(encoded instanceof String value) || value.length() > ((MAX_BYTES + 2) / 3) * 4) {
            throw new IllegalArgumentException("Tệp đính kèm tối đa 5 MiB.");
        }
        byte[] bytes = Base64.getDecoder().decode(value);
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw new IllegalArgumentException("Tệp đính kèm tối đa 5 MiB và phải có dữ liệu.");
        }
        String original = String.valueOf(data.getOrDefault("originalName", "attachment")).replace('\\', '/');
        original = original.substring(original.lastIndexOf('/') + 1);
        if (original.length() > 255) original = original.substring(0, 255);
        if (original.isBlank()) original = "attachment";
        if (allowVideo && original.toLowerCase(Locale.ROOT).endsWith(".mp4")) {
            if (!hasMp4Video(bytes)) throw new IllegalArgumentException("Video MP4 không hợp lệ.");
            return new Upload(original, "video/mp4", ".mp4", bytes);
        }
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException(allowVideo
                    ? "Chỉ nhận ảnh JPEG, PNG, GIF hoặc video MP4." : "Chỉ nhận ảnh JPEG, PNG hoặc GIF.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!Set.of("jpeg", "jpg", "png", "gif").contains(format)
                        || (long) reader.getWidth(0) * reader.getHeight(0) > 40_000_000) {
                    throw new IllegalArgumentException("Định dạng hoặc kích thước ảnh không hợp lệ.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) throw new IllegalArgumentException("Ảnh không hợp lệ.");
                image.flush();
                String suffix = format.equals("jpeg") ? "jpg" : format;
                return new Upload(original, suffix.equals("jpg") ? "image/jpeg" : "image/" + suffix, "." + suffix, bytes);
            } finally {
                reader.dispose();
            }
        }
    }

    private static boolean hasMp4Video(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes);
        Box header = box(buffer, 0, bytes.length);
        if (header == null || !header.type().equals("ftyp") || header.end() - header.data() < 8) return false;
        boolean track = false;
        boolean media = false;
        for (int offset = header.end(); offset < bytes.length;) {
            Box item = box(buffer, offset, bytes.length);
            if (item == null) return false;
            if (item.type().equals("moov")) track |= videoTrack(buffer, item);
            if (item.type().equals("mdat")) media |= item.end() > item.data();
            offset = item.end();
        }
        return track && media;
    }

    private static boolean videoTrack(ByteBuffer bytes, Box movie) {
        for (int offset = movie.data(); offset < movie.end();) {
            Box track = box(bytes, offset, movie.end());
            if (track == null) return false;
            if (track.type().equals("trak")) {
                Box media = child(bytes, track, "mdia");
                Box handler = media == null ? null : child(bytes, media, "hdlr");
                if (handler != null && handler.end() - handler.data() >= 12
                        && type(bytes, handler.data() + 8).equals("vide")) return true;
            }
            offset = track.end();
        }
        return false;
    }

    private static Box child(ByteBuffer bytes, Box parent, String name) {
        for (int offset = parent.data(); offset < parent.end();) {
            Box item = box(bytes, offset, parent.end());
            if (item == null || item.type().equals(name)) return item;
            offset = item.end();
        }
        return null;
    }

    private static Box box(ByteBuffer bytes, int offset, int limit) {
        if (limit - offset < 8) return null;
        long size = Integer.toUnsignedLong(bytes.getInt(offset));
        int header = 8;
        if (size == 1) {
            if (limit - offset < 16) return null;
            header = 16;
            size = bytes.getLong(offset + 8);
        } else if (size == 0) {
            size = limit - offset;
        }
        if (size < header || size > limit - offset) return null;
        return new Box(type(bytes, offset + 4), offset + header, offset + (int) size);
    }

    private static String type(ByteBuffer bytes, int offset) {
        return new String(bytes.array(), offset, 4, StandardCharsets.US_ASCII);
    }

    static Path store(Upload upload) throws IOException {
        Path dir = directory();
        Files.createDirectories(dir);
        Path path = Files.createFile(dir.resolve(UUID.randomUUID() + upload.suffix()));
        try {
            return Files.write(path, upload.bytes(), StandardOpenOption.WRITE);
        } catch (IOException error) {
            deleteFile(path);
            throw error;
        }
    }

    static void insert(Connection connection, Long postId, Long commentId, long user, Upload upload, Path path)
            throws SQLException {
        try (var insert = connection.prepareStatement("""
                INSERT INTO attachments(post_id,comment_id,uploader_id,stored_name,original_name,mime_type,size_bytes)
                VALUES(?,?,?,?,?,?,?)
                """)) {
            insert.setObject(1, postId, java.sql.Types.BIGINT);
            insert.setObject(2, commentId, java.sql.Types.BIGINT);
            insert.setLong(3, user);
            insert.setString(4, path.getFileName().toString());
            insert.setString(5, upload.name());
            insert.setString(6, upload.mime());
            insert.setInt(7, upload.bytes().length);
            insert.executeUpdate();
        }
    }

    static List<Path> remove(Connection connection, long postId) throws SQLException {
        List<Path> removed = new ArrayList<>();
        try (var query = connection.prepareStatement("SELECT stored_name FROM attachments WHERE post_id=?")) {
            query.setLong(1, postId);
            try (var rows = query.executeQuery()) {
                while (rows.next()) {
                    Path path = resolve(rows.getString(1));
                    if (path != null) removed.add(path);
                }
            }
        }
        try (var delete = connection.prepareStatement("DELETE FROM attachments WHERE post_id=?")) {
            delete.setLong(1, postId);
            delete.executeUpdate();
        }
        return removed;
    }

    static List<Map<String, Object>> list(Connection connection, long postId) throws SQLException {
        List<Map<String, Object>> files = new ArrayList<>();
        try (var query = connection.prepareStatement("""
                SELECT a.id,a.original_name,a.mime_type,a.size_bytes
                FROM attachments a JOIN posts p ON p.id=a.post_id AND p.status_id=1 WHERE a.post_id=? ORDER BY a.id
                """)) {
            query.setLong(1, postId);
            try (var rows = query.executeQuery()) {
                while (rows.next()) files.add(Map.of("id", rows.getLong(1), "name", rows.getString(2),
                        "mime", rows.getString(3), "size", rows.getInt(4)));
            }
        }
        return files;
    }

    static Map<String, Object> download(Connection connection, long id) throws SQLException, IOException {
        try (var query = connection.prepareStatement("""
                SELECT a.stored_name,a.original_name,a.mime_type FROM attachments a
                LEFT JOIN comments c ON c.id=a.comment_id
                JOIN posts p ON p.id=COALESCE(a.post_id,c.post_id) AND p.status_id=1
                WHERE a.id=? AND (a.comment_id IS NULL OR NOT c.deleted)
                """)) {
            query.setLong(1, id);
            try (var row = query.executeQuery()) {
                if (!row.next()) throw new IllegalArgumentException("Không tìm thấy tệp đính kèm.");
                Path path = resolve(row.getString(1));
                if (path == null || !Files.isRegularFile(path)) throw new IOException("Tệp đính kèm không còn trên Server.");
                byte[] bytes;
                try (var input = Files.newInputStream(path)) {
                    bytes = input.readNBytes(MAX_BYTES + 1);
                }
                if (bytes.length > MAX_BYTES) throw new IOException("Tệp vượt giới hạn.");
                String mime = row.getString(3);
                return Map.of("name", row.getString(2), "mime", mime,
                        mime.startsWith("video/") ? "mediaBase64" : "imageBase64",
                        Base64.getEncoder().encodeToString(bytes));
            }
        }
    }

    static void deleteFile(Path path) {
        if (path == null) return;
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // An unreferenced file is safer than invalidating a committed update.
        }
    }

    static void rollbackUpload(Connection connection, Path path, Exception failure) {
        try {
            connection.rollback();
        } catch (SQLException rollbackFailure) {
            failure.addSuppressed(rollbackFailure);
        } finally {
            deleteFile(path);
        }
    }

    private static Path directory() {
        return Path.of(System.getenv().getOrDefault("FORUM_UPLOAD_DIR", "uploads")).toAbsolutePath().normalize();
    }

    private static Path resolve(String name) {
        Path dir = directory();
        Path path = dir.resolve(name).normalize();
        return dir.equals(path.getParent()) ? path : null;
    }

    record Upload(String name, String mime, String suffix, byte[] bytes) { }

    private record Box(String type, int data, int end) { }
}
