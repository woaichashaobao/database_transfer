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
            // 词边界匹配类型名（类型名本身可能含括号如 NUMBER(10)，作为整体匹配）
            Pattern p = Pattern.compile("(?i)\\b" + Pattern.quote(srcType) + "\\b");
            result = p.matcher(result).replaceAll(tgtType);
        }
        return result;
    }
}
