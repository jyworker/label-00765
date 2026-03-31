package com.excelimport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("import_task")
public class ImportTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private Integer sheetIndex;
    private String sheetName;
    private Integer headerRow;
    private Integer dataStartRow;
    private Long connectionId;
    private String dbType;
    private String dbHost;
    private Integer dbPort;
    private String dbName;
    private String dbUsername;
    private String targetTable;
    @TableField("`create_table`")
    private Integer createTable;
    private String columnMapping;
    private String status;
    private Long totalRows;
    private Long importedRows;
    private Long errorRows;
    private Integer speed;
    private String errorMessage;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
