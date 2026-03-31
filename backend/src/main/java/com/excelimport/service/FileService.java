package com.excelimport.service;

import com.excelimport.common.BusinessException;
import com.excelimport.dto.ExcelPreviewDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;

@Slf4j
@Service
public class FileService {

    @Value("${app.upload.path:./uploads}")
    private String uploadPath;

    public Map<String, Object> upload(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || (!originalName.endsWith(".xls") && !originalName.endsWith(".xlsx"))) {
            throw new BusinessException("仅支持 .xls 和 .xlsx 格式文件");
        }

        try {
            Path dir = Paths.get(uploadPath);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            String storedName = UUID.randomUUID() + "_" + originalName;
            Path filePath = dir.resolve(storedName);
            file.transferTo(filePath.toFile());

            Map<String, Object> result = new HashMap<>();
            result.put("fileName", originalName);
            result.put("filePath", filePath.toString());
            result.put("fileSize", file.getSize());
            result.put("storedName", storedName);

            log.info("文件上传成功: {} -> {}", originalName, filePath);
            return result;
        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new BusinessException("文件上传失败: " + e.getMessage());
        }
    }

    public List<Map<String, Object>> getSheets(String filePath) {
        List<Map<String, Object>> sheets = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(new File(filePath))) {
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                Map<String, Object> info = new HashMap<>();
                info.put("index", i);
                info.put("name", sheet.getSheetName());
                info.put("rows", sheet.getPhysicalNumberOfRows());
                sheets.add(info);
            }
        } catch (Exception e) {
            log.error("读取工作表失败", e);
            throw new BusinessException("读取工作表失败: " + e.getMessage());
        }
        return sheets;
    }

    public ExcelPreviewDTO preview(String filePath, int sheetIndex, int maxRows) {
        return preview(filePath, sheetIndex, maxRows, 0);
    }

    public ExcelPreviewDTO preview(String filePath, int sheetIndex, int maxRows, int headerRowIndex) {
        ExcelPreviewDTO dto = new ExcelPreviewDTO();
        try (Workbook workbook = WorkbookFactory.create(new File(filePath))) {
            Sheet sheet = workbook.getSheetAt(sheetIndex);
            if (sheet == null) {
                throw new BusinessException("工作表不存在: index=" + sheetIndex);
            }

            // 读取表头（从指定行）
            Row headerRow = sheet.getRow(headerRowIndex);
            if (headerRow == null) {
                throw new BusinessException("指定的表头行为空，请检查表头行号设置");
            }
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                Cell cell = headerRow.getCell(i);
                String val = cell != null ? getCellStringValue(cell) : "";
                headers.add(val.isEmpty() ? "Column_" + i : val);
            }
            dto.setHeaders(headers);

            // 数据从表头下一行开始
            int dataStart = headerRowIndex + 1;
            int lastRow = sheet.getLastRowNum();
            int totalRows = lastRow - headerRowIndex; // 表头之后的行数
            dto.setTotalRows((long) Math.max(totalRows, 0));

            int limit = Math.min(maxRows, Math.max(totalRows, 0));
            // 统计信息
            List<Map<String, Object>> rows = new ArrayList<>();
            Map<String, Set<String>> distinctValues = new HashMap<>();
            Map<String, Integer> maxLengths = new HashMap<>();
            Map<String, Long> nullCounts = new HashMap<>();
            Map<String, String> inferredTypes = new HashMap<>();
            headers.forEach(h -> {
                distinctValues.put(h, new HashSet<>());
                maxLengths.put(h, 0);
                nullCounts.put(h, 0L);
                inferredTypes.put(h, "VARCHAR");
            });

            for (int i = dataStart; i < dataStart + limit; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                Map<String, Object> rowData = new LinkedHashMap<>();
                for (int j = 0; j < headers.size(); j++) {
                    Cell cell = row.getCell(j);
                    Object value = getCellValue(cell);
                    String header = headers.get(j);
                    rowData.put(header, value);

                    // 统计
                    if (value == null || value.toString().isEmpty()) {
                        nullCounts.merge(header, 1L, Long::sum);
                    } else {
                        String strVal = value.toString();
                        distinctValues.get(header).add(strVal);
                        maxLengths.merge(header, strVal.length(), Math::max);
                        inferredTypes.put(header, inferType(value, inferredTypes.get(header)));
                    }
                }
                rows.add(rowData);
            }
            dto.setRows(rows);

            // 列统计
            List<ExcelPreviewDTO.ColumnStats> stats = new ArrayList<>();
            for (String header : headers) {
                ExcelPreviewDTO.ColumnStats cs = new ExcelPreviewDTO.ColumnStats();
                cs.setName(header);
                cs.setInferredType(inferredTypes.get(header));
                cs.setNullCount(nullCounts.get(header));
                cs.setNonNullCount(limit - nullCounts.get(header));
                cs.setDistinctCount((long) distinctValues.get(header).size());
                cs.setMaxLength(maxLengths.get(header));
                stats.add(cs);
            }
            dto.setColumnStats(stats);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("预览Excel失败", e);
            throw new BusinessException("预览Excel失败: " + e.getMessage());
        }
        return dto;
    }

    public List<Map<String, Object>> getColumns(String filePath, int sheetIndex) {
        List<Map<String, Object>> columns = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(new File(filePath))) {
            Sheet sheet = workbook.getSheetAt(sheetIndex);
            Row headerRow = sheet.getRow(0);
            if (headerRow == null) return columns;

            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                Cell cell = headerRow.getCell(i);
                Map<String, Object> col = new HashMap<>();
                col.put("index", i);
                col.put("name", cell != null ? getCellStringValue(cell) : "Column_" + i);
                columns.add(col);
            }
        } catch (Exception e) {
            throw new BusinessException("读取列信息失败: " + e.getMessage());
        }
        return columns;
    }

    public void deleteFile(String filePath) {
        try {
            Files.deleteIfExists(Paths.get(filePath));
            log.info("文件已删除: {}", filePath);
        } catch (IOException e) {
            log.warn("删除文件失败: {}", filePath);
        }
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
                if (val == Math.floor(val) && !Double.isInfinite(val)) {
                    yield (long) val;
                }
                yield val;
            }
            case BOOLEAN -> cell.getBooleanCellValue();
            case FORMULA -> {
                try {
                    yield cell.getNumericCellValue();
                } catch (Exception e) {
                    yield cell.getStringCellValue();
                }
            }
            case BLANK -> null;
            default -> null;
        };
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private String inferType(Object value, String currentType) {
        if (value instanceof Boolean) return "BOOLEAN";
        if (value instanceof Long || value instanceof Integer) {
            if ("DOUBLE".equals(currentType) || "VARCHAR".equals(currentType) && !"VARCHAR".equals(currentType)) {
                return currentType;
            }
            return "BIGINT";
        }
        if (value instanceof Double || value instanceof Float) return "DOUBLE";
        String str = value.toString();
        if (str.matches("\\d{4}-\\d{2}-\\d{2}.*")) return "DATETIME";
        return "VARCHAR";
    }
}
