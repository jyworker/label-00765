# Excel 导入数据库工具 - 系统设计文档

## 1. 系统架构

```mermaid
flowchart TD
    subgraph Frontend["前端 (Vue 3 + Element Plus)"]
        A[文件上传模块] --> B[数据预览模块]
        B --> C[数据库配置模块]
        C --> D[表配置模块]
        D --> E[导入进度模块]
        F[日志查看模块]
    end

    subgraph Backend["后端 (Spring Boot 3)"]
        G[FileController] --> H[FileService]
        I[DatabaseController] --> J[DatabaseService]
        K[ImportController] --> L[ImportService]
        M[TableController] --> N[TableService]
        O[LogController] --> P[LogService]
        
        H --> Q[ExcelParser]
        L --> R[BatchImporter]
        L --> S[ProgressTracker]
        J --> T[ConnectionPool]
        N --> U[DDLGenerator]
    end

    subgraph Database["数据库层"]
        V[(MySQL)]
        W[(Oracle)]
        X[(系统元数据库 MySQL)]
    end

    Frontend -->|REST API + WebSocket| Backend
    Backend --> Database
```

## 2. ER 图

```mermaid
erDiagram
    IMPORT_TASK {
        bigint id PK
        varchar file_name
        varchar file_path
        bigint file_size
        varchar db_type
        varchar db_host
        int db_port
        varchar db_name
        varchar db_username
        varchar target_table
        tinyint create_table
        varchar status
        bigint total_rows
        bigint imported_rows
        bigint error_rows
        int speed
        datetime start_time
        datetime end_time
        datetime created_at
        datetime updated_at
    }

    IMPORT_LOG {
        bigint id PK
        bigint task_id FK
        varchar level
        varchar message
        text detail
        int row_number
        datetime created_at
    }

    DB_CONNECTION {
        bigint id PK
        varchar name
        varchar db_type
        varchar host
        int port
        varchar db_name
        varchar username
        varchar password_encrypted
        tinyint is_active
        datetime last_test_time
        datetime created_at
        datetime updated_at
    }

    IMPORT_TASK ||--o{ IMPORT_LOG : "produces"
    DB_CONNECTION ||--o{ IMPORT_TASK : "uses"
```

## 3. 接口清单

### FileController (`/api/file`)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/upload` | 上传 Excel 文件 |
| GET | `/preview/{fileId}` | 预览 Excel 数据(前100行) |
| GET | `/sheets/{fileId}` | 获取工作表列表 |
| GET | `/columns/{fileId}/{sheetIndex}` | 获取列信息 |
| DELETE | `/{fileId}` | 删除已上传文件 |

### DatabaseController (`/api/database`)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/test` | 测试数据库连接 |
| POST | `/save` | 保存数据库连接 |
| GET | `/connections` | 获取已保存连接列表 |
| DELETE | `/connections/{id}` | 删除连接 |
| GET | `/tables/{connId}` | 获取数据库表列表 |
| GET | `/table-info/{connId}/{tableName}` | 获取表结构信息 |
| GET | `/version/{connId}` | 获取数据库版本 |

### TableController (`/api/table`)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/preview-ddl` | 预览建表DDL |
| POST | `/create` | 创建新表 |
| POST | `/validate-name` | 校验表名合法性 |

### ImportController (`/api/import`)
| Method | Path | Description |
|--------|------|-------------|
| POST | `/start` | 开始导入任务 |
| POST | `/cancel/{taskId}` | 取消导入任务 |
| GET | `/progress/{taskId}` | 获取导入进度 |
| GET | `/tasks` | 获取任务列表 |
| GET | `/tasks/{taskId}` | 获取任务详情 |
| POST | `/retry/{taskId}` | 重试失败任务 |

### LogController (`/api/log`)
| Method | Path | Description |
|--------|------|-------------|
| GET | `/list` | 查询日志列表(分页) |
| GET | `/detail/{id}` | 查询日志详情 |
| GET | `/export/{taskId}` | 导出任务日志 |
| GET | `/stats/{taskId}` | 日志统计信息 |

## 4. UI/UX 规范

| 属性 | 值 |
|------|-----|
| 主色调 | `#409EFF` (Element Plus 默认蓝) |
| 成功色 | `#67C23A` |
| 警告色 | `#E6A23C` |
| 危险色 | `#F56C6C` |
| 背景色 | `#F5F7FA` |
| 卡片背景 | `#FFFFFF` |
| 卡片圆角 | `8px` |
| 卡片阴影 | `0 2px 12px rgba(0,0,0,0.08)` |
| 字体 | `'Helvetica Neue', Helvetica, 'PingFang SC', Arial, sans-serif` |
| 标题字号 | `20px` |
| 正文字号 | `14px` |
| 间距基数 | `8px` (8/16/24/32)` |
