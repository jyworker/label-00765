package com.excelimport.controller;

import com.excelimport.common.Result;
import com.excelimport.dto.TableCreateDTO;
import com.excelimport.service.TableService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/table")
@RequiredArgsConstructor
public class TableController {

    private final TableService tableService;

    @PostMapping("/preview-ddl")
    public Result<String> previewDDL(@Valid @RequestBody TableCreateDTO dto) {
        return Result.ok(tableService.previewDDL(dto));
    }

    @PostMapping("/create")
    public Result<Void> createTable(@Valid @RequestBody TableCreateDTO dto) {
        tableService.createTable(dto);
        return Result.ok("建表成功", null);
    }

    @PostMapping("/validate-name")
    public Result<Map<String, Object>> validateName(@RequestParam String tableName) {
        return Result.ok(tableService.validateTableName(tableName));
    }

    @PostMapping("/execute-ddl")
    public Result<Void> executeDDL(@RequestParam Long connectionId, @RequestBody String ddl) {
        tableService.executeDDL(connectionId, ddl);
        return Result.ok("建表成功", null);
    }
}
