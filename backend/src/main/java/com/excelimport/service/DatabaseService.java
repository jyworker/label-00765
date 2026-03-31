package com.excelimport.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.excelimport.config.DynamicDataSourceManager;
import com.excelimport.dto.DbConnectionDTO;
import com.excelimport.entity.DbConnection;
import com.excelimport.mapper.DbConnectionMapper;
import com.excelimport.util.CryptoUtil;
import com.excelimport.util.DbUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final DbConnectionMapper connectionMapper;
    private final DbUtil dbUtil;
    private final DynamicDataSourceManager dataSourceManager;

    public Map<String, Object> testConnection(DbConnectionDTO dto) {
        Map<String, Object> result = new HashMap<>();
        DbType dbType = DbType.valueOf(dto.getDbType().toUpperCase());
        long start = System.currentTimeMillis();

        try (Connection conn = dbUtil.getConnection(dbType, dto.getHost(), dto.getPort(),
                dto.getDbName(), dto.getUsername(), dto.getPassword())) {
            DatabaseMetaData meta = conn.getMetaData();
            result.put("success", true);
            result.put("dbVersion", meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion());
            result.put("responseTime", System.currentTimeMillis() - start + "ms");
            log.info("数据库连接测试成功: {}:{}/{}", dto.getHost(), dto.getPort(), dto.getDbName());
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", e.getMessage());
            log.warn("数据库连接测试失败: {}", e.getMessage());
        }
        return result;
    }

    public DbConnection saveConnection(DbConnectionDTO dto) {
        DbConnection entity = new DbConnection();
        entity.setId(dto.getId());
        entity.setName(dto.getName());
        entity.setDbType(dto.getDbType().toUpperCase());
        entity.setHost(dto.getHost());
        entity.setPort(dto.getPort());
        entity.setDbName(dto.getDbName());
        entity.setUsername(dto.getUsername());
        entity.setPasswordEncrypted(CryptoUtil.encrypt(dto.getPassword()));
        entity.setIsActive(1);

        if (dto.getId() != null) {
            connectionMapper.updateById(entity);
        } else {
            connectionMapper.insert(entity);
        }
        log.info("保存数据库连接: id={}, name={}", entity.getId(), entity.getName());
        return entity;
    }

    public List<DbConnection> listConnections() {
        return connectionMapper.selectList(
                new LambdaQueryWrapper<DbConnection>()
                        .eq(DbConnection::getIsActive, 1)
                        .orderByDesc(DbConnection::getUpdatedAt)
        );
    }

    public void deleteConnection(Long id) {
        connectionMapper.deleteById(id);
        dataSourceManager.invalidateDataSource(id);
        log.info("删除数据库连接: id={}", id);
    }

    public DbConnection getConnectionById(Long id) {
        DbConnection conn = connectionMapper.selectById(id);
        if (conn == null) {
            throw new BusinessException("数据库连接不存在: id=" + id);
        }
        return conn;
    }

    public Connection getJdbcConnection(Long connectionId) {
        DbConnection dbConn = getConnectionById(connectionId);
        DbType dbType = DbType.valueOf(dbConn.getDbType());
        String password = CryptoUtil.decrypt(dbConn.getPasswordEncrypted());
        return dbUtil.getConnection(dbType, dbConn.getHost(), dbConn.getPort(),
                dbConn.getDbName(), dbConn.getUsername(), password);
    }

    public List<String> getTables(Long connectionId) {
        List<String> tables = new ArrayList<>();
        try (Connection conn = getJdbcConnection(connectionId)) {
            DatabaseMetaData meta = conn.getMetaData();
            DbConnection dbConn = getConnectionById(connectionId);
            String schema = "MYSQL".equals(dbConn.getDbType()) ? dbConn.getDbName() : dbConn.getUsername().toUpperCase();
            try (ResultSet rs = meta.getTables(null, schema, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME"));
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("获取表列表失败: " + e.getMessage());
        }
        return tables;
    }

    public List<Map<String, Object>> getTableInfo(Long connectionId, String tableName) {
        List<Map<String, Object>> columns = new ArrayList<>();
        try (Connection conn = getJdbcConnection(connectionId)) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getColumns(null, null, tableName, "%")) {
                while (rs.next()) {
                    Map<String, Object> col = new LinkedHashMap<>();
                    col.put("name", rs.getString("COLUMN_NAME"));
                    col.put("type", rs.getString("TYPE_NAME"));
                    col.put("size", rs.getInt("COLUMN_SIZE"));
                    col.put("nullable", rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable);
                    col.put("remarks", rs.getString("REMARKS"));
                    columns.add(col);
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("获取表结构失败: " + e.getMessage());
        }
        return columns;
    }

    public Map<String, String> getDbVersion(Long connectionId) {
        Map<String, String> info = new HashMap<>();
        try (Connection conn = getJdbcConnection(connectionId)) {
            DatabaseMetaData meta = conn.getMetaData();
            info.put("product", meta.getDatabaseProductName());
            info.put("version", meta.getDatabaseProductVersion());
            info.put("driverName", meta.getDriverName());
            info.put("driverVersion", meta.getDriverVersion());
        } catch (SQLException e) {
            throw new BusinessException("获取数据库版本失败: " + e.getMessage());
        }
        return info;
    }
}
