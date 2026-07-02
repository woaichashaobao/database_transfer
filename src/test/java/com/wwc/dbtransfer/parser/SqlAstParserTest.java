package com.wwc.dbtransfer.parser;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqlAstParserTest {

    @Test
    void parse_and_reserialize_mysql() {
        List<SQLStatement> stmts = SqlAstParser.parse("SELECT * FROM user WHERE id = 1", DatabaseType.MYSQL);
        assertThat(stmts).hasSize(1);
        String out = SqlAstParser.toSqlString(stmts, DatabaseType.MYSQL);
        assertThat(out).contains("SELECT").contains("user");
    }

    @Test
    void parse_invalid_throws() {
        assertThatThrownBy(() -> SqlAstParser.parse("SELECT FROM @@@@", DatabaseType.MYSQL))
                .isInstanceOf(SqlParseException.class);
    }
}
