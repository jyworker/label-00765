package com.excelimport.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.excelimport.common.Result;
import com.excelimport.dto.ImportProgressDTO;
import com.excelimport.dto.ImportRequestDTO;
import com.excelimport.entity.ImportTask;
import com.excelimport.service.ImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImportService importService;

    @PostMapping("/start")
    public Result<ImportTask> startImport(@Valid @RequestBody ImportRequestDTO dto) {
        return Result.ok(importService.startImport(dto));
    }

    @PostMapping("/cancel/{taskId}")
    public Result<Void> cancelImport(@PathVariable Long taskId) {
        importService.cancelImport(taskId);
        return Result.ok("取消请求已发送", null);
    }

    @GetMapping("/progress/{taskId}")
    public Result<ImportProgressDTO> getProgress(@PathVariable Long taskId) {
        return Result.ok(importService.getProgress(taskId));
    }

    @GetMapping("/tasks")
    public Result<Page<ImportTask>> listTasks(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String status) {
        return Result.ok(importService.listTasks(page, size, status));
    }

    @GetMapping("/tasks/{taskId}")
    public Result<ImportTask> getTask(@PathVariable Long taskId) {
        return Result.ok(importService.getTask(taskId));
    }

    @PostMapping("/retry/{taskId}")
    public Result<ImportTask> retryImport(@PathVariable Long taskId) {
        return Result.ok(importService.retryImport(taskId));
    }
}
