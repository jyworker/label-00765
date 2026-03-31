package com.excelimport.service;

import com.excelimport.dto.TableCreateDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TableService 单元测试
 */
class TableServiceTest {

    @Test
    @DisplayName("验证合法表名")
    void testValidateTableName_valid() {
        TableService service = createServiceWithNullDeps();
        var result = service.validateTableName("user_data");
        assertTrue((Boolean) result.get("valid"));
    }

    @Test
    @DisplayName("验证非法表名 - 数字开头")
    void testValidateTableName_invalidStartsWithDigit() {
        TableService service = createServiceWithNullDeps();
        var result = service.validateTableName("123table");
        assertFalse((Boolean) result.get("valid"));
    }

    @Test
    @DisplayName("验证非法表名 - 包含特殊字符")
    void testValidateTableName_invalidSpecialChars() {
        TableService service = createServiceWithNullDeps();
        var result = service.validateTableName("my-table!");
        assertFalse((Boolean) result.get("valid"));
    }

    @Test
    @DisplayName("验证非法表名 - 超长")
    void testValidateTableName_tooLong() {
        TableService service = createServiceWithNullDeps();
        var result = service.validateTableName("a".repeat(65));
        assertFalse((Boolean) result.get("valid"));
    }

    @Test
    @DisplayName("sanitizeColumnName - 纯英文")
    void testSanitizeColumnName_english() throws Exception {
        TableService service = createServiceWithNullDeps();
        Method method = TableService.class.getDeclaredMethod("sanitizeColumnName", String.class);
        method.setAccessible(true);
        assertEquals("user_name", method.invoke(service, "user_name"));
    }

    @Test
    @DisplayName("sanitizeColumnName - 空值")
    void testSanitizeColumnName_null() throws Exception {
        TableService service = createServiceWithNullDeps();
        Method method = TableService.class.getDeclaredMethod("sanitizeColumnName", String.class);
        method.setAccessible(true);
        assertEquals("col_unknown", method.invoke(service, (String) null));
    }

    @Test
    @DisplayName("sanitizeColumnName - 数字开头")
    void testSanitizeColumnName_startsWithDigit() throws Exception {
        TableService service = createServiceWithNullDeps();
        Method method = TableService.class.getDeclaredMethod("sanitizeColumnName", String.class);
        method.setAccessible(true);
        String result = (String) method.invoke(service, "123abc");
        assertTrue(result.startsWith("col_"));
    }

    @Test
    @DisplayName("ColumnDef 默认值")
    void testColumnDefDefaults() {
        TableCreateDTO.ColumnDef col = new TableCreateDTO.ColumnDef();
        assertTrue(col.getNullable());
        assertNull(col.getComment());
    }

    private TableService createServiceWithNullDeps() {
        // 使用反射创建实例，仅用于测试不依赖外部服务的方法
        try {
            var constructor = TableService.class.getDeclaredConstructors()[0];
            constructor.setAccessible(true);
            return (TableService) constructor.newInstance(null, null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
