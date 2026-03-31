package com.excelimport.dto;

import lombok.Data;

@Data
public class ImportProgressDTO {
    private Long taskId;
    private String status;
    private Long totalRows;
    private Long importedRows;
    private Long errorRows;
    private Integer speed;
    private Double percentage;
    private String estimatedTime;
    private String errorMessage;
}
