package com.excelimport.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("import_log")
public class ImportLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long taskId;
    private String level;
    private String message;
    private String detail;
    @TableField("`row_number`")
    private Integer rowNumber;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
