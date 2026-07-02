package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.config.FunctionRule;
import com.wwc.dbtransfer.config.RuleConfigLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 函数转换（配置驱动，正则替换函数名，参数透传）。
 * @author wangwenchang
 */
@Component
public class FunctionConverter {

    @Autowired
    private RuleConfigLoader ruleConfigLoader;

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (source == target) return sql;
        FunctionRule rule = ruleConfigLoader.getFunctionRule(source);
        if (rule == null || rule.getMappings() == null) return sql;
        Map<String, String> sub = rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return sql;

        String result = sql;
        for (Map.Entry<String, String> e : sub.entrySet()) {
            String srcKey = e.getKey();           // 如 NOW()
            String tgtTpl = e.getValue();          // 如 SYSDATE
            String srcName = srcKey.contains("(") ? srcKey.substring(0, srcKey.indexOf('(')).trim() : srcKey.trim();
            String tgtName = tgtTpl.contains("(") ? tgtTpl.substring(0, tgtTpl.indexOf('(')).trim() : tgtTpl.trim();
            // (?i) 大小写不敏感，\b 词边界，捕获参数
            Pattern p = Pattern.compile("(?i)\\b" + Pattern.quote(srcName) + "\\s*\\(([^)]*)\\)");
            Matcher m = p.matcher(result);
            result = m.replaceAll(tgtName + "($1)");
        }
        return result;
    }
}
