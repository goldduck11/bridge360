package com.bridge360.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;

public final class Database implements AutoCloseable {
    private final HikariDataSource pool;
    private final EntityManagerFactory entityManagerFactory;

    public static Database fromEnvironment() {
        var env = System.getenv();
        String password = env.get("DB_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("Задайте пароль PostgreSQL в переменной окружения DB_PASSWORD");
        }
        return new Database(
                env.getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/bridge360"),
                env.getOrDefault("DB_USER", "bridge360"),
                password
        );
    }

    public Database(String url, String user, String password) {
        this(url, user, password, Map.of());
    }

    public Database(String url, String user, String password, Map<String, Object> overrides) {
        var config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(5);
        config.setMinimumIdle(1);
        config.setConnectionTimeout(5_000);
        pool = new HikariDataSource(config);
        try {
            Map<String, Object> properties = new HashMap<>();
            properties.put("jakarta.persistence.nonJtaDataSource", pool);
            properties.putAll(overrides);
            entityManagerFactory = Persistence.createEntityManagerFactory("bridge360", properties);
        } catch (RuntimeException e) {
            pool.close();
            throw e;
        }
    }

    public EntityManagerFactory entityManagerFactory() {
        return entityManagerFactory;
    }

    @Override
    public void close() {
        try {
            entityManagerFactory.close();
        } finally {
            pool.close();
        }
    }
}
