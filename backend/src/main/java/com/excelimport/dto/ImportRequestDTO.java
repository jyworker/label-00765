package com.excelimport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ImportRequestDTO {
    @NotBlank(message = "文件路径不能为空")
    private String filePath;

    @NotBlank(message = "文件名不能为空")
    private String fileName;

    private Long fileSize;

    private Integer sheetIndex = 0;

    /** 表头所在行号（从0开始，默认0即第一行） */
    private Integer headerRow = 0;

    /** 数据起始行号（从0开始，默认为 headerRow+1） */
    private Integer dataStartRow;

    @NotNull(message = "数据库连接ID不能为空")
    private Long connectionId;

    @NotBlank(message = "目标表名不能为空")
    private String targetTable;

    private Boolean createTable = false;

    /** key: Excel列索引, value: 数据库列名 */
    private Map<Integer, String> columnMapping;

    /** 自定义列类型 key: 列名, value: SQL类型 */
    private Map<String, String> columnTypes;
}
