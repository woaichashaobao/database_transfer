package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.config.DataTypeRule;
import com.wwc.dbtransfer.config.RuleConfigLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * 数据类型转换（配置驱动，词边界正则替换）。
 * @author wangwenchang
 */
@Component
public class DataTypeConverter {

    @Autowired
    private RuleConfigLoader ruleConfigLoader;

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (sql == null) return null;
        if (source == target) return sql;
        DataTypeRule rule = ruleConfigLoader.getDataTypeRule(source);
        if (rule == null || rule.getMappings() == null) return sql;
        Map<String, String> sub = rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return sql;

        String result = sql;
        for (Map.Entry<String, String> e : sub.entrySet()) {
            String srcType = e.getKey();
            String tgtType = e.getValue();
            if (srcType.equals(tgtType)) continue;
            // 用前后非单词字符断言匹配类型名，避免 \b 在含括号类型（如 NUMBER(10)）右括号后失效。
            // quote 转义源类型字面量；quoteReplacement 转义目标类型中的 $ / \ 。
            Pattern p = Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(srcType) + "(?![A-Za-z0-9_])");
            result = p.matcher(result).replaceAll(java.util.regex.Matcher.quoteReplacement(tgtType));
        }
        return result;
    }
}
