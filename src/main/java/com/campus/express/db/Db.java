package com.campus.express.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库连接配置。
 * 读取 classpath 下的 db.properties，优先级：-D 系统属性 > 环境变量 > 配置文件。
 * 例：java -Ddb.password=你的密码 -cp ... com.campus.express.App
 */
public final class Db {
    private static String host;
    private static String port;
    private static String name;
    private static String user;
    private static String password;
    private static String extraParams;
    private static boolean loaded;

    private Db() {
    }

    public static synchronized void load() {
        if (loaded) {
            return;
        }
        Properties p = new Properties();
        // 便携版优先读程序目录下的 db.properties，方便用户直接改；找不到再用打jar里的
        java.nio.file.Path external = java.nio.file.Path.of("db.properties");
        if (java.nio.file.Files.isRegularFile(external)) {
            try (InputStream in = java.nio.file.Files.newInputStream(external)) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("读取 db.properties 失败：" + e.getMessage(), e);
            }
        } else {
            try (InputStream in = Db.class.getResourceAsStream("/db.properties")) {
                if (in != null) {
                    p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                }
            } catch (IOException e) {
                throw new IllegalStateException("读取 db.properties 失败：" + e.getMessage(), e);
            }
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("缺少 MySQL 驱动，请把 lib/mysql-connector-j-9.1.0.jar 加入依赖", e);
        }
        host = value(p, "db.host", "127.0.0.1");
        port = value(p, "db.port", "3306");
        name = value(p, "db.name", "campus_express");
        user = value(p, "db.user", "root");
        password = value(p, "db.password", "");
        extraParams = value(p, "db.params", "");
        loaded = true;
    }

    private static String value(Properties p, String key, String def) {
        String v = System.getProperty(key);
        if (v != null && !v.isBlank()) {
            return v.trim();
        }
        v = System.getenv(key.toUpperCase().replace('.', '_'));
        if (v != null && !v.isBlank()) {
            return v.trim();
        }
        v = p.getProperty(key);
        return v == null ? def : v.trim();
    }

    private static String url(boolean withDatabase) {
        load();
        StringBuilder sb = new StringBuilder("jdbc:mysql://").append(host).append(':').append(port).append('/');
        if (withDatabase) {
            sb.append(name);
        }
        sb.append("?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai")
                .append("&connectTimeout=4000&socketTimeout=20000");
        if (extraParams != null && !extraParams.isBlank()) {
            sb.append('&').append(extraParams);
        }
        return sb.toString();
    }

    /** 连到指定数据库（业务连接）。 */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url(true), user, password);
    }

    /** 连到 MySQL 服务器本身（不指定库，用于自动建库）。 */
    public static Connection getServerConnection() throws SQLException {
        return DriverManager.getConnection(url(false), user, password);
    }

    public static String describe() {
        load();
        return user + "@" + host + ":" + port + "/" + name;
    }

    public static String getPassword() {
        load();
        return password;
    }

    public static String getHost() {
        load();
        return host;
    }

    public static String getPort() {
        load();
        return port;
    }

    public static String getDatabase() {
        load();
        return name;
    }

    /** 连接自检：成功返回 null，失败返回可读的错误信息。 */
    public static String check() {
        load();
        try (Connection c = getConnection()) {
            return c.isValid(3) ? null : "数据库连接无效";
        } catch (SQLException e) {
            String msg = "连接数据库失败（" + describe() + "）：" + e.getMessage();
            if (password == null || password.isBlank()) {
                msg += "\n提示：还没有填密码，可以在启动窗口里直接填，或改 src/main/resources/db.properties 的 db.password";
            }
            return msg;
        }
    }

    /** 把密码写回 db.properties（界面让你填密码时用，省得手动找文件）。 */
    public static boolean savePassword(String newPassword) {
        load();
        boolean saved = false;
        // 便携版把 db.properties 放在程序目录，源码版放在 src/main/resources，两处都试
        for (String candidate : new String[]{"db.properties", "src/main/resources/db.properties",
                "campus-express/src/main/resources/db.properties"}) {
            java.nio.file.Path path = java.nio.file.Path.of(candidate);
            if (java.nio.file.Files.isRegularFile(path)) {
                saved |= writePassword(path, newPassword);
            }
        }
        try {
            java.net.URL url = Db.class.getResource("/db.properties");
            if (url != null && "file".equals(url.getProtocol())) {
                saved |= writePassword(java.nio.file.Path.of(url.toURI()), newPassword);
            }
        } catch (Exception ignored) {
            // 打包成 jar 时写不进去，忽略
        }
        password = newPassword;
        return saved;
    }

    private static boolean writePassword(java.nio.file.Path path, String newPassword) {
        try {
            String text = java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.UTF_8);
            String replaced = text.replaceAll("(?m)^db\\.password=.*$", "db.password=" + newPassword);
            if (replaced.equals(text)) {
                replaced = text + System.lineSeparator() + "db.password=" + newPassword + System.lineSeparator();
            }
            java.nio.file.Files.writeString(path, replaced, java.nio.charset.StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
