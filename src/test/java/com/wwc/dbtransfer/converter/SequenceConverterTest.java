package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SequenceConverterTest {
    private final SequenceConverter converter = new SequenceConverter();

    @Test
    void auto_increment_mysql_to_pg() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT PRIMARY KEY)";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("SERIAL").doesNotContain("AUTO_INCREMENT");
    }

    @Test
    void auto_increment_mysql_to_dm() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT)";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.DM);
        assertThat(out).contains("IDENTITY").doesNotContain("AUTO_INCREMENT");
    }
}
