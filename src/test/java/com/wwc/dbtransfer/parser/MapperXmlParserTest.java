package com.wwc.dbtransfer.parser;

import com.wwc.dbtransfer.model.SqlSegment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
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

    @Test
    void parse_allows_doctype_without_expanding_external_entity(@TempDir Path tempDir) throws Exception {
        Path secret = tempDir.resolve("secret.txt");
        Files.write(secret, Collections.singletonList("SHOULD_NOT_BE_EXPANDED"), StandardCharsets.UTF_8);
        Path mapper = tempDir.resolve("UnsafeMapper.xml");
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<!DOCTYPE mapper [<!ENTITY xxe SYSTEM \"" + secret.toUri() + "\">]>\n"
                + "<mapper namespace=\"com.test.UnsafeMapper\">\n"
                + "    <select id=\"find\">SELECT '&xxe;'</select>\n"
                + "</mapper>\n";
        Files.write(mapper, Collections.singletonList(xml), StandardCharsets.UTF_8);

        List<SqlSegment> segs = MapperXmlParser.parse(mapper.toFile());

        assertThat(segs).hasSize(1);
        assertThat(segs.get(0).getOriginalSql()).contains("SELECT");
        assertThat(segs.get(0).getOriginalSql()).doesNotContain("SHOULD_NOT_BE_EXPANDED");
    }

    @Test
    void rewrite_locates_segment_by_id_and_tag_when_converted_list_is_partial() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);
        SqlSegment insert = segs.get(1);
        insert.setConvertedSql("INSERT INTO account(name) VALUES(#{name})");

        String out = MapperXmlParser.rewrite(f, Collections.singletonList(insert));

        assertThat(out).contains("<insert id=\"insert\">INSERT INTO account(name) VALUES(#{name})</insert>");
        assertThat(out).contains("SELECT * FROM user");
    }
    @Test
    void rewrite_skips_segments_without_converted_sql_to_keep_dynamic_tags() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);

        String out = MapperXmlParser.rewrite(f, Collections.singletonList(segs.get(0)));

        assertThat(out).contains("<where>");
        assertThat(out).contains("</where>");
        assertThat(out).contains("id = #{id}");
    }

}
