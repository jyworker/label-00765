package com.excelimport.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.excelimport.common.Result;
import com.excelimport.entity.ImportLog;
import com.excelimport.service.ImportLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/log")
@RequiredArgsConstructor
public class LogController {

    private final ImportLogService logService;

    @GetMapping("/list")
    public Result<Page<ImportLog>> listLogs(@RequestParam(required = false) Long taskId,
                                             @RequestParam(required = false) String level,
                                             @RequestParam(defaultValue = "1") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return Result.ok(logService.listLogs(taskId, level, page, size));
    }

    @GetMapping("/detail/{id}")
    public Result<ImportLog> getDetail(@PathVariable Long id) {
        return Result.ok(logService.getDetail(id));
    }

    @GetMapping("/export/{taskId}")
    public ResponseEntity<byte[]> exportLogs(@PathVariable Long taskId) {
        List<ImportLog> logs = logService.getTaskLogs(taskId);
        StringBuilder sb = new StringBuilder();
        sb.append("时间,级别,消息,行号,详情\n");
        for (ImportLog log : logs) {
            sb.append(log.getCreatedAt()).append(",")
              .append(log.getLevel()).append(",")
              .append(escapeCsv(log.getMessage())).append(",")
              .append(log.getRowNumber() != null ? log.getRowNumber() : "").append(",")
              .append(escapeCsv(log.getDetail())).append("\n");
        }
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=logs_task_" + taskId + ".csv")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(bytes);
    }

    @GetMapping("/stats/{taskId}")
    public Result<Map<String, Long>> getStats(@PathVariable Long taskId) {
        return Result.ok(logService.getStats(taskId));
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
