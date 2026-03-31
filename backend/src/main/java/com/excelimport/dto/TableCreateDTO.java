package com.excelimport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class TableCreateDTO {
    @NotNull(message = "数据库连接ID不能为空")
    private Long connectionId;

    @NotBlank(message = "表名不能为空")
    private String tableName;

    /** 列定义: [{name, type, length, nullable, comment}] */
    private List<ColumnDef> columns;

    /** 从Excel文件推断 */
    private String filePath;
    private Integer sheetIndex = 0;
    private Integer headerRow = 0;

    @Data
    public static class ColumnDef {
        private String name;
        private String type;
        private Integer length;
        private Boolean nullable = true;
        private String comment;
    }
}
