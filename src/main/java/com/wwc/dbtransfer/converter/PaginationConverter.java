package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 分页语法转换。
 * @author wangwenchang
 */
@Component
public class PaginationConverter {

    // LIMIT n OFFSET m  或  LIMIT m, n
    private static final Pattern LIMIT_OFFSET = Pattern.compile("(?is)\\bLIMIT\\s+(\\d+)(?:\\s*,\\s*(\\d+))?\\s*(?:OFFSET\\s+(\\d+))?");
    private static final Pattern ROWNUM = Pattern.compile("(?is)\\bWHERE\\s+ROWNUM\\s*<=\\s*(\\d+)");

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (sql == null || sql.isEmpty()) return sql;
        if (source == target) return sql;
        String result = sql;

        // 处理 LIMIT -> Oracle
        Matcher lm = LIMIT_OFFSET.matcher(result);
        if (lm.find() && target == DatabaseType.ORACLE && source != DatabaseType.ORACLE) {
            int limit = lm.group(2) != null ? Integer.parseInt(lm.group(2)) : Integer.parseInt(lm.group(1));
            String off = lm.group(3);
            int offset = lm.group(2) != null ? Integer.parseInt(lm.group(1)) : (off != null ? Integer.parseInt(off) : 0);
            String inner = LIMIT_OFFSET.matcher(result).replaceAll("");
            inner = inner.trim().endsWith(";") ? inner.substring(0, inner.length() - 1) : inner;
            String wrapped = "SELECT * FROM (SELECT ROWNUM rn, t.* FROM (" + inner + ") t WHERE ROWNUM <= " + (offset + limit) + ") WHERE rn > " + offset;
            return wrapped;
        }

        // 处理 ROWNUM -> LIMIT
        Matcher rm = ROWNUM.matcher(result);
        if (rm.find() && source == DatabaseType.ORACLE && target != DatabaseType.ORACLE) {
            int limit = Integer.parseInt(rm.group(1));
            String cleaned = ROWNUM.matcher(result).replaceAll("").trim();
            // 去掉可能残留的孤立 WHERE
            cleaned = cleaned.replaceAll("(?is)\\bWHERE\\s*$", "").trim();
            return cleaned + " LIMIT " + limit;
        }

        return result;
    }
}
