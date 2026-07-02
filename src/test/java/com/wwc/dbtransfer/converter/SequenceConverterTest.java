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
    void bigint_auto_increment_mysql_to_pg_uses_bigserial() {
        String sql = "CREATE TABLE t (id BIGINT AUTO_INCREMENT PRIMARY KEY)";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("BIGSERIAL").doesNotContain("BIGINT AUTO_INCREMENT");
    }

    @Test
    void auto_increment_mysql_to_dm_uses_word_boundary() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT, note VARCHAR(30) DEFAULT 'XAUTO_INCREMENTY')";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.DM);
        assertThat(out).contains("IDENTITY(1,1)");
        assertThat(out).contains("'XAUTO_INCREMENTY'");
    }

    @Test
    void auto_increment_mysql_to_oracle_uses_word_boundary() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT, note VARCHAR(30) DEFAULT 'XAUTO_INCREMENTY')";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).doesNotContain("INT AUTO_INCREMENT");
        assertThat(out).contains("'XAUTO_INCREMENTY'");
    }
}
