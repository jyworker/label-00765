package com.excelimport.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * CryptoUtil 加解密单元测试
 */
class CryptoUtilTest {

    @Test
    @DisplayName("加密后解密应还原原文")
    void testEncryptDecrypt() {
        String original = "mySecretPassword123";
        String encrypted = CryptoUtil.encrypt(original);
        assertNotNull(encrypted);
        assertNotEquals(original, encrypted);

        String decrypted = CryptoUtil.decrypt(encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    @DisplayName("加密结果不为空")
    void testEncryptNotEmpty() {
        String encrypted = CryptoUtil.encrypt("test");
        assertNotNull(encrypted);
        assertFalse(encrypted.isEmpty());
    }

    @Test
    @DisplayName("相同明文加密结果一致")
    void testEncryptDeterministic() {
        String a = CryptoUtil.encrypt("hello");
        String b = CryptoUtil.encrypt("hello");
        assertEquals(a, b);
    }

    @Test
    @DisplayName("不同明文加密结果不同")
    void testDifferentInputsDifferentOutput() {
        String a = CryptoUtil.encrypt("password1");
        String b = CryptoUtil.encrypt("password2");
        assertNotEquals(a, b);
    }

    @Test
    @DisplayName("空字符串加解密")
    void testEmptyString() {
        String encrypted = CryptoUtil.encrypt("");
        String decrypted = CryptoUtil.decrypt(encrypted);
        assertEquals("", decrypted);
    }

    @Test
    @DisplayName("中文密码加解密")
    void testChinesePassword() {
        String original = "中文密码测试";
        String encrypted = CryptoUtil.encrypt(original);
        String decrypted = CryptoUtil.decrypt(encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    @DisplayName("解密非法字符串应抛异常")
    void testDecryptInvalid() {
        assertThrows(RuntimeException.class, () -> CryptoUtil.decrypt("not-valid-base64!!!"));
    }
}
