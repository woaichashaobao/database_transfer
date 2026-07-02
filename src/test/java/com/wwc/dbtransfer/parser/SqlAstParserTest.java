package com.wwc.dbtransfer.parser;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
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

    @Test
    void toSqlString_wraps_dbtype_valueOf_failure_as_sql_parse_exception() throws Exception {
        List<SQLStatement> stmts = SqlAstParser.parse("SELECT * FROM user WHERE id = 1", DatabaseType.MYSQL);
        String originalDbType = setDruidDbType(DatabaseType.MYSQL, "not_supported_db_type");
        try {
            assertThatThrownBy(() -> SqlAstParser.toSqlString(stmts, DatabaseType.MYSQL))
                    .isInstanceOf(SqlParseException.class)
                    .hasCauseInstanceOf(IllegalArgumentException.class);
        } finally {
            setDruidDbType(DatabaseType.MYSQL, originalDbType);
        }
    }

    private String setDruidDbType(DatabaseType db, String druidDbType) throws Exception {
        Field field = DatabaseType.class.getDeclaredField("druidDbType");
        field.setAccessible(true);
        String oldValue = (String) field.get(db);

        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~java.lang.reflect.Modifier.FINAL);

        field.set(db, druidDbType);
        return oldValue;
    }
}
