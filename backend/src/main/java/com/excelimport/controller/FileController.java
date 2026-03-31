package com.excelimport.controller;

import com.excelimport.common.Result;
import com.excelimport.dto.ExcelPreviewDTO;
import com.excelimport.service.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(fileService.upload(file));
    }

    @GetMapping("/preview")
    public Result<ExcelPreviewDTO> preview(@RequestParam String filePath,
                                           @RequestParam(defaultValue = "0") int sheetIndex,
                                           @RequestParam(defaultValue = "100") int maxRows,
                                           @RequestParam(defaultValue = "0") int headerRow) {
        return Result.ok(fileService.preview(filePath, sheetIndex, maxRows, headerRow));
    }

    @GetMapping("/sheets")
    public Result<List<Map<String, Object>>> getSheets(@RequestParam String filePath) {
        return Result.ok(fileService.getSheets(filePath));
    }

    @GetMapping("/columns")
    public Result<List<Map<String, Object>>> getColumns(@RequestParam String filePath,
                                                         @RequestParam(defaultValue = "0") int sheetIndex) {
        return Result.ok(fileService.getColumns(filePath, sheetIndex));
    }

    @DeleteMapping
    public Result<Void> deleteFile(@RequestParam String filePath) {
        fileService.deleteFile(filePath);
        return Result.ok();
    }
}
