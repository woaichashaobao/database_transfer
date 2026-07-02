package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FunctionConverterTest {

    @Autowired
    private FunctionConverter converter;

    @Test
    void convert_now_mysql_to_oracle() {
        String out = converter.convert("SELECT NOW() FROM dual", DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("SYSDATE").doesNotContain("NOW()");
    }

    @Test
    void convert_ifnull_with_args() {
        String out = converter.convert("SELECT IFNULL(a, b) FROM t", DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("COALESCE(a, b)").doesNotContain("IFNULL");
    }
}
