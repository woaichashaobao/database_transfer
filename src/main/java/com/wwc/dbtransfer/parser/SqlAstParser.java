package com.wwc.dbtransfer.parser;

import com.alibaba.druid.DbType;
import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.wwc.dbtransfer.config.DatabaseType;

import java.util.List;

/**
 * Druid SQL 解析/输出封装。
 * @author wangwenchang
 */
public final class SqlAstParser {

    private SqlAstParser() {}

    /** 按源库方言解析；openGauss 复用 postgresql 解析器。 */
    public static List<SQLStatement> parse(String sql, DatabaseType db) {
        try {
            String dbType = db == DatabaseType.OPENGAUSS ? "postgresql" : db.getDruidDbType();
            return SQLUtils.parseStatements(sql, dbType);
        } catch (Exception e) {
            throw new SqlParseException("SQL解析失败[" + db + "]: " + e.getMessage(), e);
        }
    }

    /** 按目标库方言输出；openGauss 复用 postgresql 输出。 */
    public static String toSqlString(List<SQLStatement> stmts, DatabaseType db) {
        try {
            String dbType = db == DatabaseType.OPENGAUSS ? "postgresql" : db.getDruidDbType();
            return SQLUtils.toSQLString(stmts, DbType.valueOf(dbType)).trim();
        } catch (Exception e) {
            throw new SqlParseException("SQL输出失败[" + db + "]: " + e.getMessage(), e);
        }
    }
}
