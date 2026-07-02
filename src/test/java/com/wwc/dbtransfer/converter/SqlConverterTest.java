package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.SqlSegment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SqlConverterTest {
    @Autowired
    private SqlConverter converter;

    @Test
    void convert_segment_mysql_to_pg() {
        SqlSegment seg = new SqlSegment("findById", "select", "SELECT * FROM user WHERE id = #{id}");
        SqlSegment.SegStatus st = converter.convertSegment(seg, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(st).isEqualTo(SqlSegment.SegStatus.SUCCESS);
        assertThat(seg.getConvertedSql()).contains("#{id}");
    }

    @Test
    void convert_invalid_sql_failed() {
        SqlSegment seg = new SqlSegment("bad", "select", "SELECT FROM @@@@");
        SqlSegment.SegStatus st = converter.convertSegment(seg, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(st).isEqualTo(SqlSegment.SegStatus.FAILED);
        assertThat(seg.getConvertedSql()).isNull();
    }
}
