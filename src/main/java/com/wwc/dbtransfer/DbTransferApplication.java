package com.wwc.dbtransfer;

import com.wwc.dbtransfer.ui.MainApp;
import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 数据库 SQL 转换工具启动类。
 * @author wangwenchang
 */
@SpringBootApplication
public class DbTransferApplication {

    private static ConfigurableApplicationContext springContext;

    public static void main(String[] args) {
        springContext = org.springframework.boot.SpringApplication.run(DbTransferApplication.class, args);
        Application.launch(MainApp.class, args);
    }

    public static ConfigurableApplicationContext getSpringContext() {
        return springContext;
    }
}
