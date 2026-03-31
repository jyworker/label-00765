package com.excelimport.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ExcelPreviewDTO {
    private List<String> headers;
    private List<Map<String, Object>> rows;
    private Long totalRows;
    private List<ColumnStats> columnStats;

    @Data
    public static class ColumnStats {
        private String name;
        private String inferredType;
        private Long nonNullCount;
        private Long nullCount;
        private Long distinctCount;
        private Integer maxLength;
    }
}
