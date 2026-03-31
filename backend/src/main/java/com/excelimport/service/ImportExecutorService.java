package com.excelimport.service;

import cn.hutool.extra.pinyin.PinyinUtil;
import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.TaskStatus;
import com.excelimport.dto.ImportProgressDTO;
import com.excelimport.entity.ImportTask;
import com.excelimport.mapper.ImportTaskMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 导入执行器：负责异步执行导入任务、进度推送、取消控制
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportExecutorService {

    private final ImportTaskMapper taskMapper;
    private final DatabaseService databaseService;
    private final ImportLogService logService;
    private final SimpMessagingTemplate messagingTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.import.batch-size:1000}")
    private int batchSize;

    private final Map<Long, Boolean> cancelFlags = new ConcurrentHashMap<>();

    @Async("importExecutor")
    public void executeImport(Long taskId) {
        ImportTask task = taskMapper.selectById(taskId);
        if (task == null) return;

        task.setStatus(TaskStatus.RUNNING.name());
        task.setStartTime(LocalDateTime.now());
        taskMapper.updateById(task);
        logService.info(taskId, "开始导入数据");
        pushProgress(task);

        Connection jdbcConn = null;
        Workbook workbook = null;

        try {
            jdbcConn = databaseService.getJdbcConnection(task.getConnectionId());
            jdbcConn.setAutoCommit(false);

            workbook = WorkbookFactory.create(new File(task.getFilePath()));
            Sheet sheet = workbook.getSheetAt(task.getSheetIndex() != null ? task.getSheetIndex() : 0);
            task.setSheetName(sheet.getSheetName());

            int hdrRowIdx = task.getHeaderRow() != null ? task.getHeaderRow() : 0;
            int dataStartIdx = task.getDataStartRow() != null ? task.getDataStartRow() : hdrRowIdx + 1;

            Row headerRow = sheet.getRow(hdrRowIdx);
            if (headerRow == null) {
                throw new BusinessException("指定的表头行为空(行号:" + hdrRowIdx + ")，请检查设置");
            }
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                Cell cell = headerRow.getCell(i);
                headers.add(cell != null ? getCellStringValue(cell) : "col_" + i);
            }

            Map<Integer, String> columnMapping = parseColumnMapping(task.getColumnMapping(), headers);

            int lastRowNum = sheet.getLastRowNum();
            int totalRows = lastRowNum - dataStartIdx + 1;
            task.setTotalRows((long) Math.max(totalRows, 0));
            taskMapper.updateById(task);

            List<String> dbColumns = new ArrayList<>(columnMapping.values());
            String insertSql = buildInsertSql(task.getTargetTable(), dbColumns, task.getDbType());

            PreparedStatement pstmt = jdbcConn.prepareStatement(insertSql);
            long importedRows = 0;
            long errorRows = 0;
            long startTime = System.currentTimeMillis();

            for (int i = dataStartIdx; i <= lastRowNum; i++) {
                if (Boolean.TRUE.equals(cancelFlags.get(taskId))) {
                    jdbcConn.rollback();
                    task.setStatus(TaskStatus.CANCELLED.name());
                    task.setEndTime(LocalDateTime.now());
                    taskMapper.updateById(task);
                    logService.info(taskId, "导入任务已取消");
                    pushProgress(task);
                    cancelFlags.remove(taskId);
                    return;
                }

                Row row = sheet.getRow(i);
                if (row == null) continue;

                try {
                    int paramIndex = 1;
                    for (Map.Entry<Integer, String> entry : columnMapping.entrySet()) {
                        Cell cell = row.getCell(entry.getKey());
                        Object value = getCellValue(cell);
                        if (value == null) {
                            pstmt.setNull(paramIndex, java.sql.Types.VARCHAR);
                        } else {
                            pstmt.setObject(paramIndex, value);
                        }
                        paramIndex++;
                    }
                    pstmt.addBatch();
                    importedRows++;
                } catch (Exception e) {
                    errorRows++;
                    logService.error(taskId, "行 " + i + " 数据处理失败: " + e.getMessage(), null, i);
                }

                if (importedRows % batchSize == 0) {
                    pstmt.executeBatch();
                    jdbcConn.commit();
                    pstmt.clearBatch();

                    long elapsed = System.currentTimeMillis() - startTime;
                    int speed = elapsed > 0 ? (int) (importedRows * 1000 / elapsed) : 0;
                    task.setImportedRows(importedRows);
                    task.setErrorRows(errorRows);
                    task.setSpeed(speed);
                    taskMapper.updateById(task);
                    pushProgress(task);
                }
            }

            pstmt.executeBatch();
            jdbcConn.commit();
            pstmt.close();

            long elapsed = System.currentTimeMillis() - startTime;
            int speed = elapsed > 0 ? (int) (importedRows * 1000 / elapsed) : 0;

            task.setImportedRows(importedRows);
            task.setErrorRows(errorRows);
            task.setSpeed(speed);
            task.setStatus(TaskStatus.COMPLETED.name());
            task.setEndTime(LocalDateTime.now());
            taskMapper.updateById(task);

            logService.info(taskId, String.format("导入完成: 成功 %d 行, 失败 %d 行, 速度 %d 行/秒",
                    importedRows, errorRows, speed));
            pushProgress(task);

        } catch (Exception e) {
            log.error("导入任务执行失败: taskId={}", taskId, e);
            if (jdbcConn != null) {
                try { jdbcConn.rollback(); } catch (SQLException ex) { /* ignore */ }
            }
            task.setStatus(TaskStatus.FAILED.name());
            task.setErrorMessage(e.getMessage());
            task.setEndTime(LocalDateTime.now());
            taskMapper.updateById(task);
            logService.error(taskId, "导入失败: " + e.getMessage(), null, null);
            pushProgress(task);
        } finally {
            if (workbook != null) try { workbook.close(); } catch (Exception e) { /* ignore */ }
            if (jdbcConn != null) try { jdbcConn.close(); } catch (Exception e) { /* ignore */ }
            cancelFlags.remove(taskId);
        }
    }

    public void requestCancel(Long taskId) {
        cancelFlags.put(taskId, true);
        log.info("请求取消导入任务: taskId={}", taskId);
    }

    public void removeCancelFlag(Long taskId) {
        cancelFlags.remove(taskId);
    }

    private void pushProgress(ImportTask task) {
        ImportProgressDTO dto = buildProgressDTO(task);
        messagingTemplate.convertAndSend("/topic/progress/" + task.getId(), dto);
    }

    public ImportProgressDTO buildProgressDTO(ImportTask task) {
        ImportProgressDTO dto = new ImportProgressDTO();
        dto.setTaskId(task.getId());
        dto.setStatus(task.getStatus());
        dto.setTotalRows(task.getTotalRows());
        dto.setImportedRows(task.getImportedRows());
        dto.setErrorRows(task.getErrorRows());
        dto.setSpeed(task.getSpeed());
        dto.setErrorMessage(task.getErrorMessage());

        if (task.getTotalRows() != null && task.getTotalRows() > 0 && task.getImportedRows() != null) {
            double pct = (double) task.getImportedRows() / task.getTotalRows() * 100;
            dto.setPercentage(Math.round(pct * 100.0) / 100.0);
            if (task.getSpeed() != null && task.getSpeed() > 0) {
                long remaining = task.getTotalRows() - task.getImportedRows();
                long seconds = remaining / task.getSpeed();
                dto.setEstimatedTime(formatDuration(seconds));
            }
        } else {
            dto.setPercentage(0.0);
        }
        return dto;
    }

    private String formatDuration(long seconds) {
        if (seconds < 60) return seconds + "秒";
        if (seconds < 3600) return (seconds / 60) + "分" + (seconds % 60) + "秒";
        return (seconds / 3600) + "时" + ((seconds % 3600) / 60) + "分";
    }

    @SuppressWarnings("unchecked")
    private Map<Integer, String> parseColumnMapping(String mappingJson, List<String> headers) {
        Map<Integer, String> mapping = new LinkedHashMap<>();
        if (mappingJson != null && !mappingJson.isBlank()) {
            try {
                Map<String, String> raw = objectMapper.readValue(mappingJson, Map.class);
                raw.forEach((k, v) -> mapping.put(Integer.parseInt(k), v));
            } catch (Exception e) {
                log.warn("解析列映射失败，使用默认映射", e);
            }
        }
        if (mapping.isEmpty()) {
            for (int i = 0; i < headers.size(); i++) {
                mapping.put(i, sanitizeColumnName(headers.get(i)));
            }
        }
        return mapping;
    }

    private String buildInsertSql(String tableName, List<String> columns, String dbType) {
        String quote = "MYSQL".equals(dbType) ? "`" : "\"";
        StringBuilder sb = new StringBuilder("INSERT INTO ");
        sb.append(quote).append(tableName).append(quote).append(" (");
        StringJoiner colJoiner = new StringJoiner(", ");
        StringJoiner valJoiner = new StringJoiner(", ");
        for (String col : columns) {
            colJoiner.add(quote + col + quote);
            valJoiner.add("?");
        }
        sb.append(colJoiner).append(") VALUES (").append(valJoiner).append(")");
        return sb.toString();
    }

    private Object getCellValue(Cell cell) {
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(cell.getDateCellValue());
                }
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val) && !Double.isInfinite(val)) yield (long) val;
                yield val;
            }
            case BOOLEAN -> cell.getBooleanCellValue();
            case FORMULA -> {
                try { yield cell.getNumericCellValue(); }
                catch (Exception e) { yield cell.getStringCellValue(); }
            }
            default -> null;
        };
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private String sanitizeColumnName(String name) {
        if (name == null || name.isBlank()) return "col_unknown";
        boolean hasChinese = name.chars().anyMatch(c -> c >= 0x4e00 && c <= 0x9fa5);
        if (hasChinese) {
            try {
                String pinyin = PinyinUtil.getPinyin(name, "_").toLowerCase();
                pinyin = pinyin.replaceAll("[^a-z0-9_]", "_")
                        .replaceAll("_+", "_")
                        .replaceAll("^_|_$", "");
                if (pinyin.isEmpty() || Character.isDigit(pinyin.charAt(0))) {
                    pinyin = "col_" + pinyin;
                }
                return pinyin.length() > 64 ? pinyin.substring(0, 64) : pinyin;
            } catch (Exception e) {
                log.warn("拼音转换失败: {}", name, e);
            }
        }
        String sanitized = name.replaceAll("[^a-zA-Z0-9_]", "_")
                .replaceAll("_+", "_").replaceAll("^_|_$", "");
        if (sanitized.isEmpty() || Character.isDigit(sanitized.charAt(0))) sanitized = "col_" + sanitized;
        return sanitized.length() > 64 ? sanitized.substring(0, 64) : sanitized;
    }
}
