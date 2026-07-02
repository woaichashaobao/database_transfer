package com.wwc.dbtransfer.parser;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MyBatisPlaceholderReplacerTest {

    @Test
    void mask_and_restore_hash() {
        String sql = "SELECT * FROM user WHERE id = #{id} AND name = #{name}";
        MyBatisPlaceholderReplacer.Result r = MyBatisPlaceholderReplacer.mask(sql);
        assertThat(r.getMasked()).doesNotContain("#{id}");
        String restored = MyBatisPlaceholderReplacer.restore(r.getMasked(), r.getTokenMap());
        assertThat(restored).isEqualTo(sql);
    }

    @Test
    void mask_dollar_placeholder() {
        String sql = "SELECT * FROM ${tableName}";
        MyBatisPlaceholderReplacer.Result r = MyBatisPlaceholderReplacer.mask(sql);
        assertThat(r.getMasked()).doesNotContain("${tableName}");
        assertThat(MyBatisPlaceholderReplacer.restore(r.getMasked(), r.getTokenMap())).isEqualTo(sql);
    }
}
