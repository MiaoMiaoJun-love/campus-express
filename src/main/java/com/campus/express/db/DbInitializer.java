package com.campus.express.db;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 首次启动自动建库建表：直接执行 sql/schema.sql，保证 IDEA 里点运行就能用。
 * 也可以在 Navicat 里手动跑 sql/schema.sql，本类会检测到表已存在而跳过。
 */
public final class DbInitializer {

    private DbInitializer() {
    }

    public static void prepare() {
        List<String> statements = readSchema();
        try (Connection server = Db.getServerConnection(); Statement st = server.createStatement()) {
            for (String sql : statements) {
                if (sql.isBlank()) {
                    continue;
                }
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("初始化数据库失败：" + e.getMessage()
                    + "\n请确认 MySQL 已启动，且 db.properties 里的账号密码正确。", e);
        }
        DemoData.seedIfEmpty();
    }

    private static List<String> readSchema() {
        Path[] candidates = {
                Path.of("sql", "schema.sql"),
                Path.of("..", "sql", "schema.sql"),
                Path.of("campus-express", "sql", "schema.sql")
        };
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) {
                try {
                    return split(Files.readString(p, StandardCharsets.UTF_8));
                } catch (IOException e) {
                    throw new IllegalStateException("读取 " + p.toAbsolutePath() + " 失败", e);
                }
            }
        }
        try (var in = DbInitializer.class.getResourceAsStream("/sql/schema.sql")) {
            if (in != null) {
                return split(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取内置 schema.sql 失败", e);
        }
        throw new IllegalStateException("找不到 sql/schema.sql，请确认工程目录完整");
    }

    /** 按分号拆语句，忽略 -- 注释行。 */
    static List<String> split(String script) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String rawLine : script.split("\\R")) {
            String line = rawLine.strip();
            if (line.isEmpty() || line.startsWith("--") || line.startsWith("#")) {
                continue;
            }
            current.append(rawLine).append('\n');
            if (line.endsWith(";")) {
                String sql = current.toString().trim();
                sql = sql.substring(0, sql.length() - 1).trim();
                if (!sql.isEmpty()) {
                    result.add(sql);
                }
                current.setLength(0);
            }
        }
        if (!current.toString().isBlank()) {
            result.add(current.toString().trim());
        }
        return result;
    }
}
