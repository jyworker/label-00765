package com.excelimport.util;

import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.excelimport.config.DynamicDataSourcePoolManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.SQLException;

@Slf4j
@Component
public class DbUtil {

    private static DynamicDataSourcePoolManager poolManager;

    @Autowired
    public void setPoolManager(DynamicDataSourcePoolManager poolManager) {
        DbUtil.poolManager = poolManager;
    }

    public static Connection getConnection(DbType dbType, String host, int port, String dbName,
                                           String username, String password) {
        try {
            return poolManager.getConnection(dbType, host, port, dbName, username, password);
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
