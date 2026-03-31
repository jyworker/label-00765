package com.excelimport.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.TaskStatus;
import com.excelimport.dto.ImportProgressDTO;
import com.excelimport.dto.ImportRequestDTO;
import com.excelimport.entity.DbConnection;
import com.excelimport.entity.ImportTask;
import com.excelimport.mapper.ImportTaskMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 导入任务管理：负责任务的创建、查询、重试等管理操作
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportService {

    private final ImportTaskMapper taskMapper;
    private final DatabaseService databaseService;
    private final ImportLogService logService;
    private final ImportExecutorService executorService;
    private final ObjectMapper objectMapper;

    public ImportTask startImport(ImportRequestDTO dto) {
        DbConnection dbConn = databaseService.getConnectionById(dto.getConnectionId());
        ImportTask task = new ImportTask();
        task.setFileName(dto.getFileName());
        task.setFilePath(dto.getFilePath());
        task.setFileSize(dto.getFileSize());
        task.setSheetIndex(dto.getSheetIndex());
        task.setHeaderRow(dto.getHeaderRow() != null ? dto.getHeaderRow() : 0);
        task.setDataStartRow(dto.getDataStartRow() != null ? dto.getDataStartRow() : task.getHeaderRow() + 1);
        task.setConnectionId(dto.getConnectionId());
        task.setDbType(dbConn.getDbType());
        task.setDbHost(dbConn.getHost());
        task.setDbPort(dbConn.getPort());
        task.setDbName(dbConn.getDbName());
        task.setDbUsername(dbConn.getUsername());
        task.setTargetTable(dto.getTargetTable());
        task.setCreateTable(dto.getCreateTable() ? 1 : 0);
        task.setStatus(TaskStatus.PENDING.name());

        if (dto.getColumnMapping() != null) {
            try {
                task.setColumnMapping(objectMapper.writeValueAsString(dto.getColumnMapping()));
            } catch (Exception e) {
                log.warn("序列化列映射失败", e);
            }
        }

        taskMapper.insert(task);
        logService.info(task.getId(), "导入任务已创建");

        executorService.executeImport(task.getId());
        return task;
    }

    public void cancelImport(Long taskId) {
        executorService.requestCancel(taskId);
        log.info("请求取消导入任务: taskId={}", taskId);
    }

    public ImportProgressDTO getProgress(Long taskId) {
        ImportTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException("任务不存在");
        return executorService.buildProgressDTO(task);
    }

    public Page<ImportTask> listTasks(int page, int size, String status) {
        LambdaQueryWrapper<ImportTask> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(ImportTask::getStatus, status);
        }
        wrapper.orderByDesc(ImportTask::getCreatedAt);
        return taskMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public ImportTask getTask(Long taskId) {
        ImportTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException("任务不存在");
        return task;
    }

    public ImportTask retryImport(Long taskId) {
        ImportTask task = taskMapper.selectById(taskId);
        if (task == null) throw new BusinessException("任务不存在");
        if (!TaskStatus.FAILED.name().equals(task.getStatus())) {
            throw new BusinessException("只能重试失败的任务");
        }
        task.setStatus(TaskStatus.PENDING.name());
        task.setImportedRows(0L);
        task.setErrorRows(0L);
        task.setErrorMessage(null);
        task.setStartTime(null);
        task.setEndTime(null);
        taskMapper.updateById(task);
        logService.info(taskId, "任务重试");
        executorService.executeImport(taskId);
        return task;
    }
}
