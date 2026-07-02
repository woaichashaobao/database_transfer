package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 序列/自增转换。
 * @author wangwenchang
 */
@Component
public class SequenceConverter {

    private static final Pattern INT_AI = Pattern.compile("(?i)\\b(?:INT|INTEGER|BIGINT|SMALLINT|TINYINT)\\s+AUTO_INCREMENT");

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (source == target) return sql;
        if (source != DatabaseType.MYSQL) return sql;
        switch (target) {
            case POSTGRESQL:
            case OPENGAUSS:
                return INT_AI.matcher(sql).replaceAll("SERIAL");
            case DM:
                return sql.replaceAll("(?i)AUTO_INCREMENT", "IDENTITY(1,1)");
            case ORACLE:
                return sql.replaceAll("(?i)\\s+AUTO_INCREMENT", "");
            default:
                return sql;
        }
    }
}
