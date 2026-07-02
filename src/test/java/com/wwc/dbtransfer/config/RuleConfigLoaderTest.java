package com.wwc.dbtransfer.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RuleConfigLoaderTest {

    @Autowired
    private RuleConfigLoader loader;

    @Test
    void mapDataType_mysql_to_postgresql() {
        String mapped = loader.mapDataType(DatabaseType.MYSQL, DatabaseType.POSTGRESQL, "DATETIME");
        assertThat(mapped).isEqualTo("TIMESTAMP");
    }

    @Test
    void mapFunction_mysql_to_oracle() {
        String mapped = loader.mapFunction(DatabaseType.MYSQL, DatabaseType.ORACLE, "NOW()");
        assertThat(mapped).isEqualTo("SYSDATE");
    }

    @Test
    void unknownType_returnsNull() {
        assertThat(loader.mapDataType(DatabaseType.MYSQL, DatabaseType.POSTGRESQL, "FOO_BAR")).isNull();
    }

    @Test
    void nullTypeAndFunction_returnNull() {
        assertThat(loader.mapDataType(DatabaseType.MYSQL, DatabaseType.POSTGRESQL, null)).isNull();
        assertThat(loader.mapFunction(DatabaseType.MYSQL, DatabaseType.ORACLE, null)).isNull();
    }
}
