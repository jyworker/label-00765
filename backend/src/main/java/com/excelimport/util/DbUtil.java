package com.excelimport.util;

import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.excelimport.config.DynamicDataSourceManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

@Slf4j
@Component
public class DbUtil {

    private final DynamicDataSourceManager dataSourceManager;

    public DbUtil(DynamicDataSourceManager dataSourceManager) {
        this.dataSourceManager = dataSourceManager;
    }

    public Connection getConnection(DbType dbType, String host, int port, String dbName,
                                           String username, String password) {
        return dataSourceManager.getConnection(dbType, host, port, dbName, username, password);
    }

    @Deprecated
    public static Connection getConnectionDirect(DbType dbType, String host, int port, String dbName,
                                                 String username, String password) {
        try {
            Class.forName(dbType.getDriverClass());
            String url = dbType.buildUrl(host, port, dbName);
            Properties props = new Properties();
            props.setProperty("user", username);
            props.setProperty("password", password);
            props.setProperty("connectTimeout", "10000");
            props.setProperty("socketTimeout", "30000");
            return DriverManager.getConnection(url, props);
        } catch (ClassNotFoundException e) {
            throw new BusinessException("数据库驱动未找到: " + dbType.getDriverClass());
        } catch (SQLException e) {
            log.error("数据库连接失败: {}", e.getMessage());
            throw new BusinessException("数据库连接失败: " + e.getMessage());
        }
    }

    public static void closeQuietly(AutoCloseable... closeables) {
        for (AutoCloseable c : closeables) {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception e) {
                    log.warn("关闭资源失败", e);
                }
            }
        }
    }
}
