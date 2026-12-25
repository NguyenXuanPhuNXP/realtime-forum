package forum.database;
import java.sql.*;
public final class Database { private Database(){} public static Connection open() throws SQLException {String url=System.getenv().getOrDefault("FORUM_DB_URL","jdbc:mysql://localhost:3306/realtime_forum?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC");return DriverManager.getConnection(url,System.getenv().getOrDefault("FORUM_DB_USER","forum_app"),System.getenv().getOrDefault("FORUM_DB_PASSWORD","change_me"));} }
    