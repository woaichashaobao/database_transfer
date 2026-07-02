package com.wwc.dbtransfer.parser;

import com.wwc.dbtransfer.model.SqlSegment;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MapperXmlParserTest {

    @Test
    void parse_extracts_segments() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);
        assertThat(segs).hasSize(2);
        assertThat(segs.get(0).getId()).isEqualTo("findById");
        assertThat(segs.get(0).getOriginalSql()).contains("SELECT").contains("#{id}");
        assertThat(segs.get(1).getTag()).isEqualTo("insert");
    }

    @Test
    void rewrite_replaces_sql() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);
        segs.get(0).setConvertedSql("SELECT * FROM \"user\" WHERE id = #{id}");
        String out = MapperXmlParser.rewrite(f, segs);
        assertThat(out).contains("\"user\"");
    }
}
