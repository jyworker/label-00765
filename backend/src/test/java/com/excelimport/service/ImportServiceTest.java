package com.excelimport.service;

import com.excelimport.common.BusinessException;
import com.excelimport.common.enums.TaskStatus;
import com.excelimport.entity.ImportTask;
import com.excelimport.mapper.ImportTaskMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * ImportService 单元测试
 */
@ExtendWith(MockitoExtension.class)
class ImportServiceTest {

    @Mock
    private ImportTaskMapper taskMapper;
    @Mock
    private DatabaseService databaseService;
    @Mock
    private ImportLogService logService;
    @Mock
    private ImportExecutorService executorService;
    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @InjectMocks
    private ImportService importService;

    private ImportTask sampleTask;

    @BeforeEach
    void setUp() {
        sampleTask = new ImportTask();
        sampleTask.setId(1L);
        sampleTask.setFileName("test.xlsx");
        sampleTask.setStatus(TaskStatus.COMPLETED.name());
        sampleTask.setTotalRows(100L);
        sampleTask.setImportedRows(100L);
    }

    @Test
    @DisplayName("获取任务 - 存在")
    void testGetTask_exists() {
        when(taskMapper.selectById(1L)).thenReturn(sampleTask);
        ImportTask result = importService.getTask(1L);
        assertEquals("test.xlsx", result.getFileName());
    }

    @Test
    @DisplayName("获取任务 - 不存在应抛异常")
    void testGetTask_notFound() {
        when(taskMapper.selectById(999L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> importService.getTask(999L));
    }

    @Test
    @DisplayName("取消导入 - 委托给执行器")
    void testCancelImport() {
        importService.cancelImport(1L);
        verify(executorService).requestCancel(1L);
    }

    @Test
    @DisplayName("重试 - 非失败任务应抛异常")
    void testRetryImport_notFailed() {
        sampleTask.setStatus(TaskStatus.COMPLETED.name());
        when(taskMapper.selectById(1L)).thenReturn(sampleTask);
        assertThrows(BusinessException.class, () -> importService.retryImport(1L));
    }

    @Test
    @DisplayName("重试 - 失败任务应重置状态")
    void testRetryImport_failed() {
        sampleTask.setStatus(TaskStatus.FAILED.name());
        when(taskMapper.selectById(1L)).thenReturn(sampleTask);
        when(taskMapper.updateById(any())).thenReturn(1);

        ImportTask result = importService.retryImport(1L);
        assertEquals(TaskStatus.PENDING.name(), result.getStatus());
        assertEquals(0L, result.getImportedRows());
        verify(executorService).executeImport(1L);
    }
}
