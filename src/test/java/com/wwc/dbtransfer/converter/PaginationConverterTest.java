package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationConverterTest {

    private final PaginationConverter converter = new PaginationConverter();

    @Test
    void limit_offset_mysql_to_oracle() {
        String sql = "SELECT * FROM user LIMIT 10 OFFSET 20";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("ROWNUM").doesNotContain("LIMIT")
                .contains("ROWNUM <= 30").contains("rn > 20");
    }

    @Test
    void limit_mysql_to_pg_kept() {
        String sql = "SELECT * FROM user LIMIT 10";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("LIMIT 10");
    }

    @Test
    void rownum_oracle_to_mysql() {
        String sql = "SELECT * FROM user WHERE ROWNUM <= 10";
        String out = converter.convert(sql, DatabaseType.ORACLE, DatabaseType.MYSQL);
        assertThat(out).contains("LIMIT").doesNotContain("ROWNUM");
    }
}
