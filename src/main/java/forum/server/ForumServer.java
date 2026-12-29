package forum.server;
import forum.gui.frmServer;import forum.model.*;import forum.database.Database;import com.google.gson.Gson;import com.google.gson.reflect.TypeToken;import java.lang.reflect.Type;import java.io.*;import java.net.*;import java.nio.charset.StandardCharsets;import java.security.*;import java.sql.*;import java.util.*;import java.util.concurrent.*;import java.nio.file.*;import org.glassfish.tyrus.server.Server;import jakarta.websocket.*;import jakarta.websocket.server.ServerEndpoint;
public class ForumServer {private static final int MAX_COMMENT_DEPTH=8;private final ConcurrentMap<String,CompletableFuture<Response>> commentRequests=new ConcurrentHashMap<>();private final ExecutorService workers=Executors.newCachedThreadPool();private final Map<String,Long> sessions=new ConcurrentHashMap<>(),limits=new ConcurrentHashMap<>();private final Map<String,String> duplicate=new ConcurrentHashMap<>();private volatile boolean running;private ServerSocket tcp;private Server ws;private final int tcpPort,wsPort;private final frmServer ui;private final Gson gson=new Gson();public ForumServer(int tcpPort,int wsPort,frmServer ui){this.tcpPort=tcpPort;this.wsPort=wsPort;this.ui=ui;}public void start()throws Exception{tcp=new ServerSocket();tcp.bind(new InetSocketAddress("0.0.0.0",tcpPort));ws=new Server("0.0.0.0",wsPort,"/",null,Events.class);ws.start();running=true;ui.log("TCP "+tcpPort+", WebSocket "+wsPort+" đang chạy");workers.submit(()->{while(running)try{Socket s=tcp.accept();workers.submit(()->serve(s));}catch(IOException e){if(running)ui.log(e.getMessage());}});}public void stop(){running=false;try{tcp.close();ws.stop();}catch(Exception ignored){}workers.shutdownNow();ui.log("Server đã dừng");}
private void serve(Socket s){try(s;DataInputStream in=new DataInputStream(s.getInputStream());DataOutputStream out=new DataOutputStream(s.getOutputStream())){s.setSoTimeout(120000);while(true){int n=in.readInt();if(n<1||n>8*1024*1024)break;byte[] b=in.readNBytes(n);if(b.length!=n)break;Request q=gson.fromJson(new String(b,StandardCharsets.UTF_8),Request.class);Response r;try{r=dispatch(q,s.getInetAddress().getHostAddress());}catch(Exception e){r=Response.error(e.getMessage()==null?"Yêu cầu không hợp lệ":e.getMessage());}byte[] rb=gson.toJson(r).getBytes(StandardCharsets.UTF_8);out.writeInt(rb.length);out.write(rb);out.flush();}}catch(Exception e){ui.log("Client ngắt kết nối: "+e.getMessage());}}
private Response dispatch(Request q,String ip)throws Exception{Map<String,Object>d=q.data==null?Map.of():q.data;switch(q.type){case "REGISTER":{String u=str(d,"username"),p=str(d,"password");if(!u.matches("[A-Za-z0-9_]{3,32}")||p.length()<10||p.length()>128)throw new IllegalArgumentException("Tên 3-32 ký tự; mật khẩu 10-128 ký tự");try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("INSERT INTO users(username,password_hash) VALUES(?,?)")){x.setString(1,u);x.setString(2,hash(p));x.executeUpdate();}return Response.ok("Đăng ký thành công");}
case "LOGIN":{rate("login:"+ip,5,60000);String u=str(d,"username"),p=str(d,"password");try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT id,password_hash,role_id,active FROM users WHERE username=?")){x.setString(1,u);try(ResultSet r=x.executeQuery()){if(!r.next()||!verify(p,r.getString(2)))throw new IllegalArgumentException("Thông tin đăng nhập không đúng");if(!r.getBoolean(4))throw new IllegalArgumentException("Tài khoản đang bị khóa.");String t=UUID.randomUUID().toString();sessions.put(t,r.getLong(1));return Response.ok(Map.of("token",t,"role",r.getInt(3)));}}}
case "LIST":return Response.ok(PostFeatures.posts(viewer(q.token),null,null));
case "GET_POST":return Response.ok(PostFeatures.posts(viewer(q.token),num(d,"postId"),null));
case "LIST_SAVED":return Response.ok(PostFeatures.savedPage(auth(q.token,false), Math.toIntExact(((Number)d.getOrDefault("offset",0)).longValue())));
case "COMMENTS":return Response.ok(comments(num(d,"postId")));
case "EDIT_POST":{
    long uid=auth(q.token,false),pid=num(d,"postId");
    String body=postText(d);
    if(body.toLowerCase(Locale.ROOT).matches("(?s).*\\b(spamword1|spamword2|scam)\\b.*")) throw new IllegalArgumentException("Nội dung có từ khóa bị chặn");
    String mediaAction=String.valueOf(d.getOrDefault("mediaAction","KEEP"));
    if(!Set.of("KEEP","REMOVE","REPLACE").contains(mediaAction)) throw new IllegalArgumentException("Thao tác tệp không hợp lệ.");
    List<Long> originalFiles=List.of();
    PostMedia.Upload upload=null;
    if(!mediaAction.equals("KEEP")) {
        if(!(d.get("originalAttachments") instanceof List<?> files)) throw new IllegalArgumentException("Thiếu danh sách tệp hiện tại.");
        originalFiles=files.stream().map(file -> ((Number) file).longValue()).toList();
        if(mediaAction.equals("REPLACE")) {
            upload=PostMedia.prepare(d,true);
            if(upload==null) throw new IllegalArgumentException("Hãy chọn tệp thay thế.");
        }
    }
    Map<String,Object> result=PostFeatures.edit(uid,pid,str(d,"originalBody"),body,originalFiles,mediaAction,upload);
    broadcast("POST_EDITED",result);audit(uid,"POST_EDIT","post",pid);return Response.ok(result);
}
case "PIN_POST":{
    long uid=auth(q.token,true),pid=num(d,"postId");
    boolean pinned=flag(d,"pinned");
    Map<String,Object> result=PostFeatures.pin(pid,pinned);
    broadcast("POST_PINNED",result);audit(uid,pinned?"POST_PIN":"POST_UNPIN","post",pid);return Response.ok(result);
}
case "SAVE_POST":{
    long uid=auth(q.token,false),pid=num(d,"postId");
    boolean saved=flag(d,"saved");
    PostFeatures.save(uid,pid,saved);return Response.ok(Map.of("saved",saved));
}
case "REPORT_POST":{
    long uid=auth(q.token,false),pid=num(d,"postId");
    PostFeatures.report(uid,pid,text(str(d,"reason"),500));return Response.ok("Đã gửi báo cáo cho quản trị viên.");
}
case "NOTIFICATIONS":return Response.ok(PostFeatures.notifications(auth(q.token,false)));
case "UNREAD_NOTIFICATIONS":return Response.ok(PostFeatures.unread(auth(q.token,false)));
case "READ_NOTIFICATIONS":{
    long uid=auth(q.token,false);
    PostFeatures.markRead(uid,d.containsKey("id")?num(d,"id"):null);return Response.ok("Đã đánh dấu đã đọc.");
}
case "POST":return createPost(auth(q.token,false),d);
case "COMMENT":{long uid=auth(q.token,false);String requestId=d.get("requestId")==null?"":String.valueOf(d.get("requestId")).trim();if(requestId.isEmpty())return createComment(uid,d);if(!requestId.matches("[A-Fa-f0-9-]{36}"))throw new IllegalArgumentException("Mã yêu cầu bình luận không hợp lệ");return commentOnce(uid,requestId,d);}
case "ATTACHMENTS":{try(Connection c=Database.open()){return Response.ok(PostMedia.list(c,num(d,"postId")));}}
case "GET_ATTACHMENT":{try(Connection c=Database.open()){return Response.ok(PostMedia.download(c,num(d,"id")));}}
case "LIKE":return toggleLike(auth(q.token,false),num(d,"postId"));
case "LIKE_STATE":{long pid=num(d,"postId"),uid=q.token==null?0:auth(q.token,false);try(Connection c=Database.open()){return Response.ok(likeState(c,pid,uid));}}
case "RATE":return saveRating(auth(q.token,false),num(d,"postId"),(int)num(d,"stars"),Boolean.TRUE.equals(d.get("includeRating")));
case "RATE_STATE":{long pid=num(d,"postId"),uid=q.token==null?0:auth(q.token,false);try(Connection c=Database.open()){return Response.ok(ratingState(c,pid,uid));}}
case "DELETE_POST":case "DELETE_COMMENT":{long uid=auth(q.token,false),id=num(d,"id");boolean admin=isAdmin(uid);String table=q.type.equals("DELETE_POST")?"posts":"comments";try(Connection c=Database.open();PreparedStatement x=c.prepareStatement(q.type.equals("DELETE_POST")?"UPDATE posts SET status_id=2 WHERE id=? AND (author_id=? OR ?=1)":"UPDATE comments SET deleted=TRUE WHERE id=? AND (author_id=? OR ?=1)")){x.setLong(1,id);x.setLong(2,uid);x.setInt(3,admin?1:0);if(x.executeUpdate()==0)throw new IllegalArgumentException("Không có quyền hoặc nội dung không tồn tại");}audit(uid,"DELETE",table,id);broadcast(q.type,Map.of("id",id));return Response.ok("Đã xóa mềm");}
case "CHANGE_PASSWORD":{long uid=auth(q.token,false);String old=str(d,"oldPassword"),np=str(d,"newPassword");if(np.length()<10)throw new IllegalArgumentException("Mật khẩu mới tối thiểu 10 ký tự");return changePassword(uid,old,np);}
case "ADMIN_LIST_USERS":{auth(q.token,true);return Response.ok(adminQuery("SELECT id,username,role_id,active,created_at FROM users ORDER BY id DESC LIMIT 500"));}
case "ADMIN_LIST_POSTS":{auth(q.token,true);return Response.ok(adminQuery("SELECT p.id,u.username,p.status_id,p.created_at,LEFT(p.body,500) body FROM posts p JOIN users u ON u.id=p.author_id ORDER BY p.id DESC LIMIT 500"));}
case "ADMIN_LIST_COMMENTS":{auth(q.token,true);return Response.ok(adminQuery("SELECT c.id,c.post_id,c.parent_comment_id,u.username,c.deleted,c.created_at,LEFT(c.body,300) body FROM comments c JOIN users u ON u.id=c.author_id ORDER BY c.id DESC LIMIT 500"));}
case "ADMIN_LIST_REPORTS":{
    auth(q.token,true);
    return Response.ok(adminQuery("""
            SELECT r.id,r.post_id,u.username reporter,r.reason,
                   CAST(r.created_at AS CHAR) AS created_at, CAST(r.resolved_at AS CHAR) AS resolved_at,
                   p.status_id,LEFT(p.body,300) body
            FROM post_reports r JOIN users u ON u.id=r.reporter_id JOIN posts p ON p.id=r.post_id
            ORDER BY r.resolved_at IS NOT NULL,r.id DESC LIMIT 500
            """));
}
case "ADMIN_RESOLVE_REPORT":{
    long uid=auth(q.token,true),id=num(d,"id");
    PostFeatures.resolveReport(uid,id);audit(uid,"REPORT_RESOLVE","post_report",id);return Response.ok("Đã xử lý báo cáo.");
}
case "ADMIN_TOGGLE_USER":case "ADMIN_DISABLE":{
    long admin=auth(q.token,true),target=num(d,"userId");
    Boolean requested=null;
    if(q.type.equals("ADMIN_DISABLE")) requested=false;
    else if(d.containsKey("active")) requested=flag(d,"active");
    return setAccountStatus(admin,target,requested);
}
default:throw new IllegalArgumentException("Lệnh không hỗ trợ");}}
private Response commentOnce(long uid,String requestId,Map<String,Object> data)throws Exception{String key=uid+":"+requestId;CompletableFuture<Response> mine=new CompletableFuture<>();CompletableFuture<Response> existing=commentRequests.putIfAbsent(key,mine);if(existing!=null)return existing.get();try{Response response=createComment(uid,data);mine.complete(response);trimCommentRequests();return response;}catch(Exception e){mine.completeExceptionally(e);commentRequests.remove(key,mine);throw e;}}
private void trimCommentRequests(){if(commentRequests.size()<=10000)return;for(var entry:commentRequests.entrySet()){if(commentRequests.size()<=8000)break;if(entry.getValue().isDone())commentRequests.remove(entry.getKey(),entry.getValue());}}
private Response createComment(long uid, Map<String, Object> data) throws Exception {
    long postId = num(data, "postId");
    String body = text(str(data, "body"), 2000);
    rate("comment:" + uid, 8, 60000);
    String duplicateKey = uid + ":comment";
    String bodyHash = Integer.toHexString(body.toLowerCase(Locale.ROOT).hashCode());
    if (bodyHash.equals(duplicate.get(duplicateKey))) throw new IllegalArgumentException("Nội dung lặp, vui lòng chỉnh sửa");
    if (body.toLowerCase(Locale.ROOT).matches("(?s).*\\b(spamword1|spamword2|scam)\\b.*")) {
        throw new IllegalArgumentException("Nội dung có từ khóa bị chặn");
    }
    Object parentValue = data.get("parentId");
    Long parentId = parentValue == null ? null : ((Number) parentValue).longValue();
    PostMedia.Upload upload = PostMedia.prepare(data, false);
    Path stored = null;
    long commentId;
    Map<String, Object> comment = new LinkedHashMap<>();
    try (Connection connection = Database.open()) {
        connection.setAutoCommit(false);
        try {
            long postAuthor = PostFeatures.lockActivePost(connection, postId).authorId();
            if (parentId != null) validateCommentParent(connection, parentId, postId);
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO comments(post_id,author_id,parent_comment_id,body) VALUES(?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1, postId);
                insert.setLong(2, uid);
                if (parentId == null) insert.setNull(3, Types.BIGINT);
                else insert.setLong(3, parentId);
                insert.setString(4, body);
                insert.executeUpdate();
                try (ResultSet keys = insert.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Không nhận được ID bình luận");
                    commentId = keys.getLong(1);
                }
            }
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT u.username,c.created_at FROM comments c JOIN users u ON u.id=c.author_id WHERE c.id=?")) {
                query.setLong(1, commentId);
                try (ResultSet row = query.executeQuery()) {
                    if (!row.next()) throw new SQLException("Không tìm thấy bình luận vừa gửi");
                    comment.put("author", row.getString("username"));
                    comment.put("created", row.getTimestamp("created_at").toString());
                }
            }
            PostFeatures.notifyActivity(connection, postAuthor, uid, postId, commentId);
            if (parentId != null) {
                try (PreparedStatement query = connection.prepareStatement("SELECT author_id FROM comments WHERE id=?")) {
                    query.setLong(1, parentId);
                    try (ResultSet row = query.executeQuery()) {
                        if (row.next() && row.getLong(1) != postAuthor) {
                            PostFeatures.notifyActivity(connection, row.getLong(1), uid, postId, commentId);
                        }
                    }
                }
            }
            if (upload != null) {
                stored = PostMedia.store(upload);
                PostMedia.insert(connection, null, commentId, uid, upload, stored);
            }
            connection.commit();
        } catch (Exception error) {
            PostMedia.rollbackUpload(connection, stored, error);
            throw error;
        }
    }
    duplicate.put(duplicateKey, bodyHash);
    comment.put("id", commentId);
    comment.put("postId", postId);
    comment.put("parentId", parentId);
    comment.put("body", body);
    broadcast("COMMENT", comment);
    audit(uid, "COMMENT_CREATE", "comment", commentId);
    return Response.ok(Boolean.TRUE.equals(data.get("includeComment")) ? comment : commentId);
}
private void validateCommentParent(Connection c,long parentId,long postId)throws Exception{long current=parentId;int replyDepth=1;while(true){try(PreparedStatement x=c.prepareStatement("SELECT post_id,parent_comment_id,deleted FROM comments WHERE id=? FOR UPDATE")){x.setLong(1,current);try(ResultSet r=x.executeQuery()){if(!r.next()||r.getLong(1)!=postId||r.getBoolean(3))throw new IllegalArgumentException("Bình luận cha không hợp lệ");Object ancestor=r.getObject(2);if(ancestor==null)return;if(++replyDepth>MAX_COMMENT_DEPTH)throw new IllegalArgumentException("Luồng trả lời tối đa " + MAX_COMMENT_DEPTH + " cấp");current=((Number)ancestor).longValue();}}}}private long viewer(String token) {
    return token == null ? 0 : sessions.getOrDefault(token, 0L);
}

private Response setAccountStatus(long admin, long target, Boolean requested) throws SQLException {
    if (target == admin) throw new IllegalArgumentException("Không thể khóa tài khoản đang đăng nhập.");
    boolean active;
    try (Connection connection = Database.open()) {
        connection.setAutoCommit(false);
        try {
            boolean current;
            try (PreparedStatement query = connection.prepareStatement("SELECT active FROM users WHERE id=? FOR UPDATE")) {
                query.setLong(1, target);
                try (ResultSet row = query.executeQuery()) {
                    if (!row.next()) throw new IllegalArgumentException("Không tìm thấy tài khoản.");
                    current = row.getBoolean(1);
                }
            }
            active = requested == null ? !current : requested;
            if (active != current) {
                try (PreparedStatement update = connection.prepareStatement("UPDATE users SET active=? WHERE id=?")) {
                    update.setBoolean(1, active);
                    update.setLong(2, target);
                    update.executeUpdate();
                }
            }
            connection.commit();
        } catch (SQLException | RuntimeException error) {
            connection.rollback();
            throw error;
        }
    }
    audit(admin, active ? "USER_UNLOCK" : "USER_LOCK", "user", target);
    return Response.ok(active ? "Đã mở khóa tài khoản." : "Đã khóa tài khoản.");
}

private boolean flag(Map<String,Object> data, String name) {
    if (data.get(name) instanceof Boolean value) return value;
    throw new IllegalArgumentException("Thiếu trạng thái " + name);
}

private String postText(Map<String,Object> data) {
    String body=str(data,"body").trim();
    if(body.length()>4000) throw new IllegalArgumentException("Nội dung tối đa 4000 ký tự.");
    return body;
}

private Response createPost(long user, Map<String,Object> data) throws Exception {
    String body=postText(data);
    PostMedia.Upload upload=PostMedia.prepare(data,true);
    if(body.isEmpty() && upload==null) throw new IllegalArgumentException("Hãy nhập nội dung hoặc đính kèm tệp.");
    if(body.isEmpty()) rate("post:"+user,8,60000);
    else spam(user,"post",body);
    long id;
    Path stored=null;
    try(Connection connection=Database.open()) {
        connection.setAutoCommit(false);
        try {
            try(var insert=connection.prepareStatement("INSERT INTO posts(author_id,body) VALUES(?,?)",Statement.RETURN_GENERATED_KEYS)) {
                insert.setLong(1,user);
                insert.setString(2,body);
                insert.executeUpdate();
                try(var keys=insert.getGeneratedKeys()) {
                    if(!keys.next()) throw new SQLException("Không nhận được ID bài viết.");
                    id=keys.getLong(1);
                }
            }
            if(upload!=null) {
                stored=PostMedia.store(upload);
                PostMedia.insert(connection,id,null,user,upload,stored);
            }
            connection.commit();
        } catch(Exception error) {
            PostMedia.rollbackUpload(connection, stored, error);
            throw error;
        }
    }
    broadcast("POST",Map.of("id",id,"author",username(user),"body",body));
    audit(user,"POST_CREATE","post",id);
    return Response.ok(id);
}

private Response toggleLike(long uid, long postId) throws SQLException {
    Map<String, Object> state;
    try (Connection connection = Database.open()) {
        connection.setAutoCommit(false);
        try {
            long postAuthor = PostFeatures.lockActivePost(connection, postId).authorId();
            int removed;
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM post_likes WHERE post_id=? AND user_id=?")) {
                delete.setLong(1, postId);
                delete.setLong(2, uid);
                removed = delete.executeUpdate();
            }
            if (removed == 0) {
                try (PreparedStatement insert = connection.prepareStatement("INSERT INTO post_likes(post_id,user_id) VALUES(?,?)")) {
                    insert.setLong(1, postId);
                    insert.setLong(2, uid);
                    insert.executeUpdate();
                }
                PostFeatures.notifyActivity(connection, postAuthor, uid, postId, null);
            }
            state = likeState(connection, postId, uid);
            connection.commit();
        } catch (Exception error) {
            connection.rollback();
            throw error;
        }
    }
    broadcast("LIKE", Map.of("postId", postId, "likes", state.get("likes")));
    audit(uid, "LIKE_TOGGLE", "post", postId);
    return Response.ok(state);
}

private Map<String, Object> likeState(Connection connection, long postId, long uid) throws SQLException {
    String sql = "SELECT COUNT(*) AS likes, COUNT(CASE WHEN user_id=? THEN 1 END) AS liked FROM post_likes WHERE post_id=?";
    try (PreparedStatement query = connection.prepareStatement(sql)) {
        query.setLong(1, uid);
        query.setLong(2, postId);
        try (ResultSet rows = query.executeQuery()) {
            rows.next();
            return Map.of("likes", rows.getLong("likes"), "liked", rows.getLong("liked") != 0);
        }
    }
}

private void lockPost(Connection connection, long postId) throws SQLException {
    try (PreparedStatement lock = connection.prepareStatement("SELECT id FROM posts WHERE id=? FOR UPDATE")) {
        lock.setLong(1, postId);
        try (ResultSet rows = lock.executeQuery()) {
            if (!rows.next()) throw new IllegalArgumentException("Không tìm thấy bài viết.");
        }
    }
}

private Response saveRating(long uid, long postId, int stars, boolean includeRating) throws SQLException {
    if (stars < 1 || stars > 5) throw new IllegalArgumentException("Chọn từ 1 đến 5 sao");
    rate("rate:" + uid, 30, 60000);
    Map<String, Object> state;
    try (Connection connection = Database.open()) {
        connection.setAutoCommit(false);
        try {
            lockPost(connection, postId);
            try (PreparedStatement upsert = connection.prepareStatement(
                    "INSERT INTO ratings(post_id,user_id,stars) VALUES(?,?,?) ON DUPLICATE KEY UPDATE stars=VALUES(stars)")) {
                upsert.setLong(1, postId);
                upsert.setLong(2, uid);
                upsert.setInt(3, stars);
                upsert.executeUpdate();
            }
            try (PreparedStatement history = connection.prepareStatement(
                    "INSERT INTO rating_history(rating_id,stars) SELECT id,stars FROM ratings WHERE post_id=? AND user_id=?")) {
                history.setLong(1, postId);
                history.setLong(2, uid);
                history.executeUpdate();
            }
            state = ratingState(connection, postId, uid);
            connection.commit();
        } catch (Exception error) {
            connection.rollback();
            throw error;
        }
    }
    broadcast("RATE", Map.of("postId", postId, "stars", stars, "average", state.get("average"), "ratings", state.get("ratings")));
    audit(uid, "RATE", "post", postId);
    return Response.ok(includeRating ? state : "Đã đánh giá");
}

private Map<String, Object> ratingState(Connection connection, long postId, long uid) throws SQLException {
    String sql = "SELECT COALESCE(AVG(stars),0),COUNT(*),COALESCE(MAX(CASE WHEN user_id=? THEN stars END),0) FROM ratings WHERE post_id=?";
    try (PreparedStatement query = connection.prepareStatement(sql)) {
        query.setLong(1, uid);
        query.setLong(2, postId);
        try (ResultSet rows = query.executeQuery()) {
            rows.next();
            return Map.of("average", rows.getDouble(1), "ratings", rows.getLong(2), "myStars", rows.getInt(3));
        }
    }
}
private Object adminQuery(String sql)throws Exception{var rows=new ArrayList<Map<String,Object>>();try(Connection c=Database.open();PreparedStatement x=c.prepareStatement(sql);ResultSet r=x.executeQuery()){ResultSetMetaData md=r.getMetaData();while(r.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=md.getColumnCount();i++)row.put(md.getColumnLabel(i),r.getObject(i));rows.add(row);}}return rows;}private Object comments(long pid)throws Exception{var a=new ArrayList<Map<String,Object>>();try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT c.id,c.parent_comment_id,c.body,u.username,c.created_at FROM comments c JOIN users u ON u.id=c.author_id WHERE c.post_id=? AND c.deleted=FALSE ORDER BY c.id")){x.setLong(1,pid);try(ResultSet r=x.executeQuery()){while(r.next()){Map<String,Object>m=new HashMap<>();m.put("id",r.getLong(1));m.put("parentId",r.getObject(2));m.put("body",r.getString(3));m.put("author",r.getString(4));m.put("created",r.getTimestamp(5).toString());a.add(m);}}}return a;}
private long auth(String t,boolean admin){Long id=t==null?null:sessions.get(t);if(id==null)throw new IllegalArgumentException("Đăng nhập lại");try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT active,role_id FROM users WHERE id=?")){x.setLong(1,id);try(ResultSet r=x.executeQuery()){if(!r.next()||!r.getBoolean(1))throw new IllegalArgumentException("Tài khoản đã bị vô hiệu hóa");if(admin&&r.getInt(2)!=2)throw new IllegalArgumentException("Chỉ quản trị viên");}}catch(SQLException e){throw new IllegalArgumentException("Không xác minh được phiên");}return id;}private boolean isAdmin(long id){try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT role_id=2 FROM users WHERE id=? AND active=TRUE")){x.setLong(1,id);try(ResultSet r=x.executeQuery()){return r.next()&&r.getBoolean(1);}}catch(Exception e){return false;}}
private void rate(String k,int max,long window){long now=System.currentTimeMillis(),prev=limits.getOrDefault(k,0L);if(now-prev<window/max)throw new IllegalArgumentException("Thao tác quá nhanh, vui lòng thử lại");limits.put(k,now);}private void spam(long uid,String kind,String s){rate(kind+":"+uid,8,60000);String key=uid+":"+kind,hash=Integer.toHexString(s.trim().toLowerCase().hashCode());String old=duplicate.put(key,hash);if(hash.equals(old))throw new IllegalArgumentException("Nội dung lặp, vui lòng chỉnh sửa");if(s.toLowerCase().matches("(?s).*\\b(spamword1|spamword2|scam)\\b.*"))throw new IllegalArgumentException("Nội dung có từ khóa bị chặn");}
private String text(String s,int max){s=s.trim();if(s.isEmpty()||s.length()>max)throw new IllegalArgumentException("Độ dài nội dung không hợp lệ");return s;}private String str(Map<String,Object>d,String k){Object x=d.get(k);if(x==null)throw new IllegalArgumentException("Thiếu "+k);return String.valueOf(x);}private long num(Map<String,Object>d,String k){return ((Number)d.get(k)).longValue();}private String username(long id)throws Exception{try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT username FROM users WHERE id=?")){x.setLong(1,id);try(ResultSet r=x.executeQuery()){r.next();return r.getString(1);}}}
private String hash(String p)throws Exception{byte[] salt=new byte[16];SecureRandom.getInstanceStrong().nextBytes(salt);byte[] h=derive(p,salt);return Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(h);}private boolean verify(String p,String v)throws Exception{String[] z=v.split(":");return MessageDigest.isEqual(derive(p,Base64.getDecoder().decode(z[0])),Base64.getDecoder().decode(z[1]));}private byte[] derive(String p,byte[]salt)throws Exception{var spec=new javax.crypto.spec.PBEKeySpec(p.toCharArray(),salt,210000,256);return javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}private String userHash(long id)throws Exception{try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("SELECT password_hash FROM users WHERE id=?")){x.setLong(1,id);try(ResultSet r=x.executeQuery()){r.next();return r.getString(1);}}}private Response changePassword(long id,String old,String np)throws Exception{String h=userHash(id);if(!verify(old,h))throw new IllegalArgumentException("Mật khẩu hiện tại sai");try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("UPDATE users SET password_hash=? WHERE id=?")){x.setString(1,hash(np));x.setLong(2,id);x.executeUpdate();}return Response.ok("Đổi mật khẩu thành công");}
private void audit(long uid,String action,String type,long id){try(Connection c=Database.open();PreparedStatement x=c.prepareStatement("INSERT INTO audit_logs(actor_id,action,entity_type,entity_id) VALUES(?,?,?,?)")){x.setLong(1,uid);x.setString(2,action);x.setString(3,type);x.setLong(4,id);x.executeUpdate();}catch(Exception e){ui.log("Audit: "+e.getMessage());}}
private void broadcast(String type,Object data){Events.push(new Gson().toJson(Map.of("type",type,"data",data)));} @ServerEndpoint(value="/events") public static class Events{static final Set<Session> clients=ConcurrentHashMap.newKeySet();@OnOpen public void open(Session s){clients.add(s);}@OnClose public void close(Session s){clients.remove(s);}@OnError public void error(Session s,Throwable t){clients.remove(s);}static void push(String m){for(Session s:clients)try{s.getAsyncRemote().sendText(m);}catch(Exception ignored){clients.remove(s);}}}
}















