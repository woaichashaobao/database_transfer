package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.config.RuleConfigLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 保留字转义：对目标库保留字作为列名/表名出现时加双引号。
 * @author wangwenchang
 */
@Component
public class KeywordConverter {

    @Autowired
    private RuleConfigLoader ruleConfigLoader;

    // SELECT 后列列表 / FROM 后表名 中的标识符
    private static final Pattern SELECT_COLS = Pattern.compile("(?is)(\\bSELECT\\b)(.*?)(\\bFROM\\b)");
    private static final Pattern FROM_TABLE = Pattern.compile("(?is)\\bFROM\\s+([a-zA-Z_][a-zA-Z0-9_]*)");

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        Set<String> keywords = ruleConfigLoader.getKeywords(target);
        if (keywords.isEmpty()) return sql;

        // SELECT 列列表中的保留字列名
        Matcher sm = SELECT_COLS.matcher(sql);
        if (sm.find()) {
            String cols = sm.group(2);
            for (String kw : keywords) {
                cols = cols.replaceAll("(?i)\\b" + Pattern.quote(kw) + "\\b", "\"" + kw.toLowerCase() + "\"");
            }
            sql = sql.substring(0, sm.start(2)) + cols + sql.substring(sm.end(2));
        }
        // FROM 表名
        Matcher fm = FROM_TABLE.matcher(sql);
        StringBuffer sb = new StringBuffer();
        while (fm.find()) {
            String tbl = fm.group(1);
            String repl = tbl;
            if (keywords.contains(tbl.toUpperCase())) {
                repl = "\"" + tbl.toLowerCase() + "\"";
            }
            fm.appendReplacement(sb, "FROM " + Matcher.quoteReplacement(repl));
        }
        fm.appendTail(sb);
        return sb.toString();
    }
}
