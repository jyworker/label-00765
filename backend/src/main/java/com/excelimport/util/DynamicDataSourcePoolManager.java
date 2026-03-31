package com.excelimport.util;

import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class DynamicDataSourcePoolManager {

    private static final Map<String, HikariDataSource> DATA_SOURCE_POOL = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_ACCESS_TIME = new ConcurrentHashMap<>();
    private static final long POOL_EXPIRE_TIME = TimeUnit.MINUTES.toMillis(30);
    private static final ScheduledExecutorService CLEANER_EXECUTOR = Executors.newSingleThreadScheduledExecutor();

    private static final int MINIMUM_IDLE = 2;
    private static final int MAXIMUM_POOL_SIZE = 10;
    private static final long CONNECTION_TIMEOUT = TimeUnit.SECONDS.toMillis(10);
    private static final long IDLE_TIMEOUT = TimeUnit.MINUTES.toMillis(5);
    private static final long MAX_LIFETIME = TimeUnit.MINUTES.toMillis(30);

    static {
        startCleanupTask();
    }

    private DynamicDataSourcePoolManager() {
    }

    private static String buildPoolKey(DbType dbType, String host, int port, String dbName, String username) {
        return String.format("%s_%s_%d_%s_%s", dbType.name(), host, port, dbName, username);
    }

    public static Connection getConnection(DbType dbType, String host, int port, String dbName,
                                           String username, String password) {
        String poolKey = buildPoolKey(dbType, host, port, dbName, username);
        LAST_ACCESS_TIME.put(poolKey, System.currentTimeMillis());

        HikariDataSource dataSource = DATA_SOURCE_POOL.get(poolKey);
        if (dataSource == null || dataSource.isClosed()) {
            synchronized (DynamicDataSourcePoolManager.class) {
                dataSource = DATA_SOURCE_POOL.get(poolKey);
                if (dataSource == null || dataSource.isClosed()) {
                    dataSource = createDataSource(dbType, host, port, dbName, username, password);
                    DATA_SOURCE_POOL.put(poolKey, dataSource);
                    log.info("创建数据库连接池: {}:{}/{} 当前连接池总数: {}", host, port, dbName, DATA_SOURCE_POOL.size());
                }
            }
        }

        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            log.error("从连接池获取连接失败: {}", e.getMessage());
            removePool(poolKey);
            throw new BusinessException("数据库连接失败: " + e.getMessage());
        }
    }

    private static HikariDataSource createDataSource(DbType dbType, String host, int port, String dbName,
                                                     String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName(dbType.getDriverClass());
        config.setJdbcUrl(dbType.buildUrl(host, port, dbName));
        config.setUsername(username);
        config.setPassword(password);

        config.setMinimumIdle(MINIMUM_IDLE);
        config.setMaximumPoolSize(MAXIMUM_POOL_SIZE);
        config.setConnectionTimeout(CONNECTION_TIMEOUT);
        config.setIdleTimeout(IDLE_TIMEOUT);
        config.setMaxLifetime(MAX_LIFETIME);
        config.setAutoCommit(true);

        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");

        return new HikariDataSource(config);
    }

    private static void startCleanupTask() {
        CLEANER_EXECUTOR.scheduleAtFixedRate(() -> {
            try {
                cleanupExpiredPools();
            } catch (Exception e) {
                log.error("清理过期连接池失败", e);
            }
        }, 5, 5, TimeUnit.MINUTES);
    }

    private static void cleanupExpiredPools() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> entry : LAST_ACCESS_TIME.entrySet()) {
            String poolKey = entry.getKey();
            long lastAccess = entry.getValue();
            if (now - lastAccess > POOL_EXPIRE_TIME) {
                removePool(poolKey);
                log.info("清理过期连接池: {}, 原因: 超过30分钟未使用", poolKey);
            }
        }
    }

    private static void removePool(String poolKey) {
        HikariDataSource dataSource = DATA_SOURCE_POOL.remove(poolKey);
        LAST_ACCESS_TIME.remove(poolKey);
        if (dataSource != null && !dataSource.isClosed()) {
            try {
                dataSource.close();
            } catch (Exception e) {
                log.warn("关闭连接池失败", e);
            }
        }
    }

    public static void shutdown() {
        CLEANER_EXECUTOR.shutdown();
        for (HikariDataSource dataSource : DATA_SOURCE_POOL.values()) {
            if (!dataSource.isClosed()) {
                dataSource.close();
            }
        }
        DATA_SOURCE_POOL.clear();
        LAST_ACCESS_TIME.clear();
        log.info("所有连接池已关闭");
    }

    public static int getActivePoolCount() {
        return DATA_SOURCE_POOL.size();
    }
}
