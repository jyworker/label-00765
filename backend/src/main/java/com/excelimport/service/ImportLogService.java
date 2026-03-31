package com.excelimport.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.excelimport.entity.ImportLog;
import com.excelimport.mapper.ImportLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImportLogService {

    private final ImportLogMapper logMapper;

    public void addLog(Long taskId, String level, String message, String detail, Integer rowNumber) {
        ImportLog logEntry = new ImportLog();
        logEntry.setTaskId(taskId);
        logEntry.setLevel(level);
        logEntry.setMessage(message);
        logEntry.setDetail(detail);
        logEntry.setRowNumber(rowNumber);
        logMapper.insert(logEntry);
    }

    public void info(Long taskId, String message) {
        addLog(taskId, "INFO", message, null, null);
    }

    public void warn(Long taskId, String message, Integer rowNumber) {
        addLog(taskId, "WARN", message, null, rowNumber);
    }

    public void error(Long taskId, String message, String detail, Integer rowNumber) {
        addLog(taskId, "ERROR", message, detail, rowNumber);
    }

    public Page<ImportLog> listLogs(Long taskId, String level, int page, int size) {
        LambdaQueryWrapper<ImportLog> wrapper = new LambdaQueryWrapper<>();
        if (taskId != null) wrapper.eq(ImportLog::getTaskId, taskId);
        if (level != null && !level.isBlank()) wrapper.eq(ImportLog::getLevel, level);
        wrapper.orderByDesc(ImportLog::getCreatedAt);
        return logMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public ImportLog getDetail(Long id) {
        return logMapper.selectById(id);
    }

    public List<ImportLog> getTaskLogs(Long taskId) {
        return logMapper.selectList(
                new LambdaQueryWrapper<ImportLog>()
                        .eq(ImportLog::getTaskId, taskId)
                        .orderByAsc(ImportLog::getCreatedAt)
        );
    }

    public Map<String, Long> getStats(Long taskId) {
        Map<String, Long> stats = new HashMap<>();
        List<ImportLog> logs = getTaskLogs(taskId);
        stats.put("total", (long) logs.size());
        stats.put("info", logs.stream().filter(l -> "INFO".equals(l.getLevel())).count());
        stats.put("warn", logs.stream().filter(l -> "WARN".equals(l.getLevel())).count());
        stats.put("error", logs.stream().filter(l -> "ERROR".equals(l.getLevel())).count());
        return stats;
    }
}
