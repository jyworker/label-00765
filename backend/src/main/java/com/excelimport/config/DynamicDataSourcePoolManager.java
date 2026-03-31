package com.excelimport.config;

import com.excelimport.common.enums.DbType;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class DynamicDataSourcePoolManager {

    private final Map<String, HikariDataSource> dataSourceMap = new ConcurrentHashMap<>();

    private String getPoolKey(DbType dbType, String host, int port, String dbName, String username) {
        return String.format("%s:%s:%d:%s:%s", dbType, host, port, dbName, username);
    }

    public Connection getConnection(DbType dbType, String host, int port, String dbName,
                                     String username, String password) throws SQLException {
        String poolKey = getPoolKey(dbType, host, port, dbName, username);
        HikariDataSource dataSource = dataSourceMap.get(poolKey);

        if (dataSource == null || dataSource.isClosed()) {
            synchronized (this) {
                dataSource = dataSourceMap.get(poolKey);
                if (dataSource == null || dataSource.isClosed()) {
                    dataSource = createDataSource(dbType, host, port, dbName, username, password);
                    dataSourceMap.put(poolKey, dataSource);
                    log.info("创建数据库连接池: {}", poolKey);
                }
            }
        }

        return dataSource.getConnection();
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
        config.setConnectionTimeout(10000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(1800000);
        config.setConnectionTestQuery(dbType == DbType.MYSQL ? "SELECT 1" : "SELECT 1 FROM DUAL");

        return new HikariDataSource(config);
    }

    public void closePool(DbType dbType, String host, int port, String dbName, String username) {
        String poolKey = getPoolKey(dbType, host, port, dbName, username);
        HikariDataSource dataSource = dataSourceMap.remove(poolKey);
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            log.info("关闭数据库连接池: {}", poolKey);
        }
    }

    @PreDestroy
    public void closeAllPools() {
        log.info("应用关闭，正在关闭所有数据库连接池...");
        dataSourceMap.forEach((key, dataSource) -> {
            if (!dataSource.isClosed()) {
                dataSource.close();
                log.info("关闭连接池: {}", key);
            }
        });
        dataSourceMap.clear();
    }
}
