package com.excelimport.util;

import com.excelimport.common.enums.DbType;
import lombok.extern.slf4j.Slf4j;

import java.sql.Connection;

@Slf4j
public class DbUtil {

    public static Connection getConnection(DbType dbType, String host, int port, String dbName,
                                           String username, String password) {
        return DynamicDataSourcePoolManager.getConnection(dbType, host, port, dbName, username, password);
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
