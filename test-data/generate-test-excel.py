#!/usr/bin/env python3
"""
生成测试用 Excel 文件，用于验证 Excel 导入工具功能。
使用方法: pip install openpyxl && python generate-test-excel.py
"""
import os

try:
    from openpyxl import Workbook
except ImportError:
    print("请先安装 openpyxl: pip install openpyxl")
    exit(1)

wb = Workbook()

# Sheet1: 标准测试数据（中文表头）
ws1 = wb.active
ws1.title = "商户数据"

# 第1行: 标题行（非表头）
ws1.append(["商户数据导入模板 - 请勿修改表头"])
# 第2行: 说明行
ws1.append(["填写说明：请按照下方表头格式填写数据"])
# 第3行: 实际表头（headerRow=2，从0开始计数）
ws1.append(["商户账号", "商户名称", "联系电话", "注册日期", "交易金额", "是否活跃"])

# 数据行
test_data = [
    ["SH001", "测试商户A", "13800138001", "2024-01-15", 15680.50, "是"],
    ["SH002", "测试商户B", "13800138002", "2024-02-20", 23450.00, "是"],
    ["SH003", "测试商户C", "13800138003", "2024-03-10", 8900.75, "否"],
    ["SH004", "测试商户D", "13800138004", "2024-04-05", 45200.30, "是"],
    ["SH005", "测试商户E", "13800138005", "2024-05-18", 12300.00, "否"],
    ["SH006", "测试商户F", "13800138006", "2024-06-22", 67800.90, "是"],
    ["SH007", "测试商户G", "13800138007", "2024-07-30", 3450.25, "否"],
    ["SH008", "测试商户H", "13800138008", "2024-08-12", 98700.00, "是"],
    ["SH009", "测试商户I", "13800138009", "2024-09-01", 5600.80, "是"],
    ["SH010", "测试商户J", "13800138010", "2024-10-15", 34500.60, "否"],
]

for row in test_data:
    ws1.append(row)

# Sheet2: 英文表头数据
ws2 = wb.create_sheet("English Data")
ws2.append(["id", "name", "email", "age", "salary", "department"])
en_data = [
    [1, "Alice", "alice@example.com", 28, 75000, "Engineering"],
    [2, "Bob", "bob@example.com", 35, 85000, "Marketing"],
    [3, "Charlie", "charlie@example.com", 42, 95000, "Engineering"],
    [4, "Diana", "diana@example.com", 31, 72000, "HR"],
    [5, "Eve", "eve@example.com", 26, 68000, "Design"],
]
for row in en_data:
    ws2.append(row)

output_path = os.path.join(os.path.dirname(__file__), "test-import-data.xlsx")
wb.save(output_path)
print(f"测试文件已生成: {output_path}")
print(f"Sheet1 '商户数据': 含标题行，表头在第3行(headerRow=3)，10条数据")
print(f"Sheet2 'English Data': 表头在第1行(headerRow=1)，5条数据")
