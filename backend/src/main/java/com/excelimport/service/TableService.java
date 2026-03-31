package com.excelimport.service;

import cn.hutool.extra.pinyin.PinyinUtil;
import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.DbType;
import com.excelimport.dto.ExcelPreviewDTO;
import com.excelimport.dto.TableCreateDTO;
import com.excelimport.entity.DbConnection;
import com.excelimport.util.DbUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.Statement;
import java.util.*;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class TableService {

    private final DatabaseService databaseService;
    private final FileService fileService;

    private static final Pattern TABLE_NAME_PATTERN = Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]{0,63}$");

    public Map<String, Object> validateTableName(String tableName) {
        Map<String, Object> result = new HashMap<>();
        boolean valid = TABLE_NAME_PATTERN.matcher(tableName).matches();
        result.put("valid", valid);
        if (!valid) {
            result.put("message", "表名只能包含字母、数字和下划线，且以字母或下划线开头，最长64字符");
        }
        return result;
    }

    public String previewDDL(TableCreateDTO dto) {
        DbConnection dbConn = databaseService.getConnectionById(dto.getConnectionId());
        DbType dbType = DbType.valueOf(dbConn.getDbType());

        List<TableCreateDTO.ColumnDef> columns = dto.getColumns();
        if ((columns == null || columns.isEmpty()) && dto.getFilePath() != null) {
            columns = inferColumnsFromExcel(dto.getFilePath(), dto.getSheetIndex(),
                    dto.getHeaderRow() != null ? dto.getHeaderRow() : 0);
        }
        if (columns == null || columns.isEmpty()) {
            throw new BusinessException("列定义不能为空");
        }

        return generateDDL(dbType, dto.getTableName(), columns);
    }

    public void createTable(TableCreateDTO dto) {
        String ddl = previewDDL(dto);
        executeDDL(dto.getConnectionId(), ddl);
    }

    /**
     * 执行用户手动编辑的 DDL 语句
     */
    public void executeDDL(Long connectionId, String ddl) {
        if (ddl == null || ddl.isBlank()) {
            throw new BusinessException("DDL 语句不能为空");
        }
        // 基本安全校验：只允许 CREATE TABLE
        String trimmed = ddl.trim().toUpperCase();
        if (!trimmed.startsWith("CREATE TABLE") && !trimmed.startsWith("CREATE  TABLE")) {
            throw new BusinessException("仅允许执行 CREATE TABLE 语句");
        }
        try (Connection conn = databaseService.getJdbcConnection(connectionId);
             Statement stmt = conn.createStatement()) {
            stmt.execute(ddl);
            log.info("执行DDL成功");
        } catch (Exception e) {
            log.error("执行DDL失败: {}", e.getMessage());
            throw new BusinessException("执行DDL失败: " + e.getMessage());
        }
    }

    private List<TableCreateDTO.ColumnDef> inferColumnsFromExcel(String filePath, int sheetIndex, int headerRowIndex) {
        ExcelPreviewDTO preview = fileService.preview(filePath, sheetIndex, 100, headerRowIndex);
        List<TableCreateDTO.ColumnDef> columns = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();

        for (int idx = 0; idx < preview.getColumnStats().size(); idx++) {
            ExcelPreviewDTO.ColumnStats stat = preview.getColumnStats().get(idx);
            TableCreateDTO.ColumnDef col = new TableCreateDTO.ColumnDef();

            String originalName = stat.getName();
            String colName;
            if (originalName == null || originalName.isBlank()) {
                colName = "col_" + idx;
            } else {
                // 将中文转为拼音，非中文字符保留
                colName = toPinyinColumnName(originalName.trim());
            }

            // 去重处理
            String lowerName = colName.toLowerCase();
            if (usedNames.contains(lowerName)) {
                colName = colName + "_" + idx;
                lowerName = colName.toLowerCase();
            }
            usedNames.add(lowerName);

            col.setName(colName);
            col.setNullable(stat.getNullCount() > 0);
            col.setComment(originalName); // 保留原始中文名作为注释

            switch (stat.getInferredType()) {
                case "BIGINT" -> {
                    col.setType("BIGINT");
                    col.setLength(null);
                }
                case "DOUBLE" -> {
                    col.setType("DOUBLE");
                    col.setLength(null);
                }
                case "DATETIME" -> {
                    col.setType("DATETIME");
                    col.setLength(null);
                }
                case "BOOLEAN" -> {
                    col.setType("TINYINT");
                    col.setLength(1);
                }
                default -> {
                    col.setType("VARCHAR");
                    col.setLength(Math.max(stat.getMaxLength() * 2, 255));
                }
            }
            columns.add(col);
        }
        return columns;
    }

    private String generateDDL(DbType dbType, String tableName, List<TableCreateDTO.ColumnDef> columns) {
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE TABLE ").append(quoteIdentifier(dbType, tableName)).append(" (\n");
        sb.append("  id BIGINT ");
        if (dbType == DbType.MYSQL) {
            sb.append("AUTO_INCREMENT PRIMARY KEY,\n");
        } else {
            sb.append("GENERATED ALWAYS AS IDENTITY PRIMARY KEY,\n");
        }

        for (int i = 0; i < columns.size(); i++) {
            TableCreateDTO.ColumnDef col = columns.get(i);
            sb.append("  ").append(quoteIdentifier(dbType, col.getName())).append(" ");
            sb.append(mapSqlType(dbType, col.getType(), col.getLength()));
            if (Boolean.FALSE.equals(col.getNullable())) {
                sb.append(" NOT NULL");
            }
            if (dbType == DbType.MYSQL && col.getComment() != null) {
                sb.append(" COMMENT '").append(col.getComment().replace("'", "''")).append("'");
            }
            if (i < columns.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append(")");
        if (dbType == DbType.MYSQL) {
            sb.append(" ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");
        }
        sb.append(";");
        return sb.toString();
    }

    private String mapSqlType(DbType dbType, String type, Integer length) {
        if (dbType == DbType.ORACLE) {
            return switch (type.toUpperCase()) {
                case "VARCHAR" -> "VARCHAR2(" + (length != null ? length : 255) + ")";
                case "BIGINT" -> "NUMBER(19)";
                case "INT", "INTEGER" -> "NUMBER(10)";
                case "DOUBLE" -> "NUMBER(20,6)";
                case "DATETIME" -> "TIMESTAMP";
                case "TINYINT" -> "NUMBER(1)";
                case "TEXT" -> "CLOB";
                default -> "VARCHAR2(255)";
            };
        }
        // MySQL
        return switch (type.toUpperCase()) {
            case "VARCHAR" -> "VARCHAR(" + (length != null ? length : 255) + ")";
            case "BIGINT" -> "BIGINT";
            case "INT", "INTEGER" -> "INT";
            case "DOUBLE" -> "DOUBLE";
            case "DATETIME" -> "DATETIME";
            case "TINYINT" -> "TINYINT(" + (length != null ? length : 4) + ")";
            case "TEXT" -> "TEXT";
            default -> "VARCHAR(255)";
        };
    }

    private String quoteIdentifier(DbType dbType, String name) {
        if (dbType == DbType.MYSQL) return "`" + name + "`";
        return "\"" + name + "\"";
    }

    private String sanitizeColumnName(String name) {
        if (name == null || name.isBlank()) return "col_unknown";
        String sanitized = name.replaceAll("[^a-zA-Z0-9_\\u4e00-\\u9fa5]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
        if (sanitized.isEmpty() || Character.isDigit(sanitized.charAt(0))) {
            sanitized = "col_" + sanitized;
        }
        return sanitized.length() > 64 ? sanitized.substring(0, 64) : sanitized;
    }

    /**
     * 将包含中文的列名转为拼音格式的合法列名
     * 例如: "商户账号" -> "shang_hu_zhang_hao"
     *       "门店ID" -> "men_dian_id"
     */
    private String toPinyinColumnName(String name) {
        if (name == null || name.isBlank()) return "col_unknown";

        // 检查是否包含中文字符
        boolean hasChinese = name.chars().anyMatch(c -> c >= 0x4e00 && c <= 0x9fa5);
        if (!hasChinese) {
            // 纯英文/数字，直接做 sanitize
            return sanitizeColumnName(name);
        }

        try {
            // 使用 hutool PinyinUtil 转拼音，用下划线分隔
            String pinyin = PinyinUtil.getPinyin(name, "_").toLowerCase();
            // 清理非法字符
            pinyin = pinyin.replaceAll("[^a-z0-9_]", "_")
                    .replaceAll("_+", "_")
                    .replaceAll("^_|_$", "");
            if (pinyin.isEmpty() || Character.isDigit(pinyin.charAt(0))) {
                pinyin = "col_" + pinyin;
            }
            return pinyin.length() > 64 ? pinyin.substring(0, 64) : pinyin;
        } catch (Exception e) {
            log.warn("拼音转换失败: {}, 使用sanitize方式", name, e);
            return sanitizeColumnName(name);
        }
    }
}
