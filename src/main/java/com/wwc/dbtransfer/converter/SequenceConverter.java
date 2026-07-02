package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 序列/自增转换。
 * @author wangwenchang
 */
@Component
public class SequenceConverter {

    private static final Pattern INT_AI = Pattern.compile("(?i)\\b(BIGINT|INT|INTEGER|SMALLINT|TINYINT)\\s+AUTO_INCREMENT\\b");

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (source == target) return sql;
        if (source != DatabaseType.MYSQL) return sql;
        switch (target) {
            case POSTGRESQL:
            case OPENGAUSS:
                return convertAutoIncrementToSerial(sql);
            case DM:
                return sql.replaceAll("(?i)\\bAUTO_INCREMENT\\b", "IDENTITY(1,1)");
            case ORACLE:
                return sql.replaceAll("(?i)\\s+\\bAUTO_INCREMENT\\b", "");
            default:
                return sql;
        }
    }

    private String convertAutoIncrementToSerial(String sql) {
        Matcher matcher = INT_AI.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String replacement = "BIGINT".equalsIgnoreCase(matcher.group(1)) ? "BIGSERIAL" : "SERIAL";
            matcher.appendReplacement(sb, replacement);
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
