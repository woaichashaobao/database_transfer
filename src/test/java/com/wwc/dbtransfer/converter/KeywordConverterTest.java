package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class KeywordConverterTest {
    @Autowired
    private KeywordConverter converter;

    @Test
    void quote_reserved_word_desc_in_pg() {
        // DESC 是 pg 保留字，作为列名出现时加引号
        String sql = "SELECT desc FROM t";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("\"desc\"");
    }
}
