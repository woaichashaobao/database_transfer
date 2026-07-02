package com.wwc.dbtransfer;

import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 数据库 SQL 转换工具启动类。
 * SpringBoot 非 Web，启动后交由 JavaFX 接管 UI。
 *
 * @author wangwenchang
 */
@SpringBootApplication
public class DbTransferApplication {

    private static ConfigurableApplicationContext springContext;

    public static void main(String[] args) {
        springContext = org.springframework.boot.SpringApplication.run(DbTransferApplication.class, args);
        // JavaFX 在 Task 16 的 MainApp 中实现 Application，此处先占位打印
        System.out.println("SpringBoot 启动完成，待接入 JavaFX UI（Task 16）。");
    }

    public static ConfigurableApplicationContext getSpringContext() {
        return springContext;
    }
}
