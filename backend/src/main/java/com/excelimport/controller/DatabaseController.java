package com.excelimport.controller;

import com.excelimport.common.Result;
import com.excelimport.dto.DbConnectionDTO;
import com.excelimport.entity.DbConnection;
import com.excelimport.service.DatabaseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/database")
@RequiredArgsConstructor
public class DatabaseController {

    private final DatabaseService databaseService;

    @PostMapping("/test")
    public Result<Map<String, Object>> testConnection(@Valid @RequestBody DbConnectionDTO dto) {
        return Result.ok(databaseService.testConnection(dto));
    }

    @PostMapping("/save")
    public Result<DbConnection> saveConnection(@Valid @RequestBody DbConnectionDTO dto) {
        return Result.ok(databaseService.saveConnection(dto));
    }

    @GetMapping("/connections")
    public Result<List<DbConnection>> listConnections() {
        return Result.ok(databaseService.listConnections());
    }

    @DeleteMapping("/connections/{id}")
    public Result<Void> deleteConnection(@PathVariable Long id) {
        databaseService.deleteConnection(id);
        return Result.ok();
    }

    @GetMapping("/tables/{connId}")
    public Result<List<String>> getTables(@PathVariable Long connId) {
        return Result.ok(databaseService.getTables(connId));
    }

    @GetMapping("/table-info/{connId}/{tableName}")
    public Result<List<Map<String, Object>>> getTableInfo(@PathVariable Long connId,
                                                           @PathVariable String tableName) {
        return Result.ok(databaseService.getTableInfo(connId, tableName));
    }

    @GetMapping("/version/{connId}")
    public Result<Map<String, String>> getDbVersion(@PathVariable Long connId) {
        return Result.ok(databaseService.getDbVersion(connId));
    }
}
