package com.excelimport.common.enums;

import lombok.Getter;

@Getter
public enum DbType {
    MYSQL("MySQL", "com.mysql.cj.jdbc.Driver", "jdbc:mysql://%s:%d/%s?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false"),
    ORACLE("Oracle", "oracle.jdbc.OracleDriver", "jdbc:oracle:thin:@%s:%d:%s");

    private final String label;
    private final String driverClass;
    private final String urlTemplate;

    DbType(String label, String driverClass, String urlTemplate) {
        this.label = label;
        this.driverClass = driverClass;
        this.urlTemplate = urlTemplate;
    }

    public String buildUrl(String host, int port, String dbName) {
        return String.format(urlTemplate, host, port, dbName);
    }
}
