package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DataTypeConverterTest {

    @Autowired
    private DataTypeConverter converter;

    @Test
    void convert_datetime_mysql_to_pg() {
        String out = converter.convert("CREATE TABLE t (create_time DATETIME)", DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("TIMESTAMP").doesNotContain("DATETIME");
    }

    @Test
    void convert_text_mysql_to_oracle() {
        String out = converter.convert("CREATE TABLE t (content TEXT)", DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("CLOB");
    }
}
