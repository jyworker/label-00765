-- Excel Import Tool Database Schema
CREATE DATABASE IF NOT EXISTS excel_import DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE excel_import;

-- 数据库连接配置表
CREATE TABLE IF NOT EXISTS db_connection (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL COMMENT '连接名称',
    db_type VARCHAR(20) NOT NULL COMMENT '数据库类型: MYSQL, ORACLE',
    host VARCHAR(255) NOT NULL COMMENT '主机地址',
    port INT NOT NULL COMMENT '端口号',
    db_name VARCHAR(100) NOT NULL COMMENT '数据库名/SID',
    username VARCHAR(100) NOT NULL COMMENT '用户名',
    password_encrypted VARCHAR(500) NOT NULL COMMENT '加密密码',
    is_active TINYINT DEFAULT 1 COMMENT '是否可用',
    last_test_time DATETIME COMMENT '最后测试时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_db_type (db_type),
    INDEX idx_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据库连接配置';

-- 导入任务表
CREATE TABLE IF NOT EXISTS import_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL COMMENT '文件名',
    file_path VARCHAR(500) NOT NULL COMMENT '文件路径',
    file_size BIGINT DEFAULT 0 COMMENT '文件大小(bytes)',
    sheet_index INT DEFAULT 0 COMMENT '工作表索引',
    sheet_name VARCHAR(100) COMMENT '工作表名称',
    header_row INT DEFAULT 0 COMMENT '表头行号(从0开始)',
    data_start_row INT DEFAULT 1 COMMENT '数据起始行号(从0开始)',
    connection_id BIGINT COMMENT '数据库连接ID',
    db_type VARCHAR(20) COMMENT '数据库类型',
    db_host VARCHAR(255) COMMENT '数据库主机',
    db_port INT COMMENT '数据库端口',
    db_name VARCHAR(100) COMMENT '数据库名',
    db_username VARCHAR(100) COMMENT '数据库用户名',
    target_table VARCHAR(200) NOT NULL COMMENT '目标表名',
    `create_table` TINYINT DEFAULT 0 COMMENT '是否新建表',
    column_mapping TEXT COMMENT '列映射JSON',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态: PENDING,RUNNING,COMPLETED,FAILED,CANCELLED',
    total_rows BIGINT DEFAULT 0 COMMENT '总行数',
    imported_rows BIGINT DEFAULT 0 COMMENT '已导入行数',
    error_rows BIGINT DEFAULT 0 COMMENT '错误行数',
    speed INT DEFAULT 0 COMMENT '导入速度(行/秒)',
    error_message TEXT COMMENT '错误信息',
    start_time DATETIME COMMENT '开始时间',
    end_time DATETIME COMMENT '结束时间',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_created (created_at),
    INDEX idx_connection (connection_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入任务';

-- 导入日志表
CREATE TABLE IF NOT EXISTS import_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id BIGINT NOT NULL COMMENT '任务ID',
    level VARCHAR(10) NOT NULL DEFAULT 'INFO' COMMENT '日志级别: INFO, WARN, ERROR',
    message VARCHAR(1000) NOT NULL COMMENT '日志消息',
    detail TEXT COMMENT '详细信息',
    `row_number` INT COMMENT '行号',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_task_id (task_id),
    INDEX idx_level (level),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入日志';
