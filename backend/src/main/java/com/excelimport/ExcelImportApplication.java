package com.excelimport;

import com.excelimport.util.DynamicDataSourcePoolManager;
import jakarta.annotation.PreDestroy;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.excelimport.mapper")
@EnableAsync
public class ExcelImportApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExcelImportApplication.class, args);
    }

    @PreDestroy
    public void destroy() {
        DynamicDataSourcePoolManager.shutdown();
    }
}
