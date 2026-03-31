package com.excelimport.config;

import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Slf4j
@Component
public class DynamicDataSourceManager {

    private final Map<String, HikariDataSource> dataSourceCache = new ConcurrentHashMap<>();
    private final Map<String, Long> lastAccessTime = new ConcurrentHashMap<>();
    private ScheduledExecutorService cleaner;

    private static final long IDLE_TIMEOUT = 30 * 60 * 1000;
    private static final long CLEANUP_INTERVAL = 10 * 60 * 1000;

    @PostConstruct
    public void init() {
        cleaner = Executors.newSingleThreadScheduledExecutor();
        cleaner.scheduleAtFixedRate(this::cleanupIdleDataSources, CLEANUP_INTERVAL, CLEANUP_INTERVAL, TimeUnit.MILLISECONDS);
        log.info("动态数据源管理器初始化完成");
    }

    @PreDestroy
    public void destroy() {
        if (cleaner != null) {
            cleaner.shutdown();
        }
        dataSourceCache.values().forEach(ds -> {
            try {
                ds.close();
            } catch (Exception e) {
                log.warn("关闭数据源失败", e);
            }
        });
        dataSourceCache.clear();
        log.info("动态数据源管理器已关闭");
    }

    private String generateKey(DbType dbType, String host, int port, String dbName, String username) {
        return String.format("%s:%s:%d:%s:%s", dbType, host, port, dbName, username);
    }

    private HikariDataSource createDataSource(DbType dbType, String host, int port, String dbName,
                                              String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setDriverClassName(dbType.getDriverClass());
        config.setJdbcUrl(dbType.buildUrl(host, port, dbName));
        config.setUsername(username);
        config.setPassword(password);

        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);
        config.setConnectionTimeout(10000);
        config.setLeakDetectionThreshold(60000);

        config.addDataSourceProperty("connectTimeout", "10000");
        config.addDataSourceProperty("socketTimeout", "30000");

        String poolName = String.format("Hikari-%s-%s-%d", dbType, host, port);
        config.setPoolName(poolName);

        HikariDataSource dataSource = new HikariDataSource(config);
        log.info("创建数据源连接池: {}", poolName);
        return dataSource;
    }

    public Connection getConnection(DbType dbType, String host, int port, String dbName,
                                    String username, String password) {
        String key = generateKey(dbType, host, port, dbName, username);

        try {
            HikariDataSource dataSource = dataSourceCache.computeIfAbsent(key, k ->
                createDataSource(dbType, host, port, dbName, username, password)
            );

            lastAccessTime.put(key, System.currentTimeMillis());
            return dataSource.getConnection();
        } catch (SQLException e) {
            log.error("从连接池获取连接失败: {}", e.getMessage());
            dataSourceCache.remove(key);
            lastAccessTime.remove(key);
            throw new BusinessException("数据库连接失败: " + e.getMessage());
        }
    }

    private void cleanupIdleDataSources() {
        long now = System.currentTimeMillis();
        dataSourceCache.keySet().removeIf(key -> {
            Long lastAccess = lastAccessTime.get(key);
            if (lastAccess != null && now - lastAccess > IDLE_TIMEOUT) {
                HikariDataSource ds = dataSourceCache.get(key);
                try {
                    ds.close();
                    log.info("清理闲置数据源连接池: {}", key);
                } catch (Exception e) {
                    log.warn("关闭闲置数据源失败: {}", key, e);
                }
                lastAccessTime.remove(key);
                return true;
            }
            return false;
        });
    }

    public void invalidateDataSource(Long connectionId) {
        dataSourceCache.keySet().removeIf(key -> key.contains(connectionId.toString()));
        log.info("失效数据源连接池: connectionId={}", connectionId);
    }

    public Map<String, Object> getPoolStats() {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("activePools", dataSourceCache.size());
        dataSourceCache.forEach((key, ds) -> {
            Map<String, Object> poolStats = new java.util.HashMap<>();
            poolStats.put("activeConnections", ds.getHikariPoolMXBean().getActiveConnections());
            poolStats.put("idleConnections", ds.getHikariPoolMXBean().getIdleConnections());
            poolStats.put("totalConnections", ds.getHikariPoolMXBean().getTotalConnections());
            poolStats.put("threadsAwaitingConnection", ds.getHikariPoolMXBean().getThreadsAwaitingConnection());
            stats.put(key, poolStats);
        });
        return stats;
    }
}
