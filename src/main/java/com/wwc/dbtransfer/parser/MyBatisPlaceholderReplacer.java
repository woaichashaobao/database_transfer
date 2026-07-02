package com.wwc.dbtransfer.parser;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MyBatis #{} / ${} 占位符的 mask/restore。
 * Druid 无法解析 MyBatis 占位符，转换前先替换为令牌，转换后还原。
 * @author wangwenchang
 */
public final class MyBatisPlaceholderReplacer {

    private static final Pattern PATTERN = Pattern.compile("#\\{[^}]*}|\\$\\{[^}]*}");

    private MyBatisPlaceholderReplacer() {}

    public static Result mask(String sql) {
        Map<String, String> tokenMap = new LinkedHashMap<>();
        Matcher m = PATTERN.matcher(sql);
        StringBuffer sb = new StringBuffer();
        int idx = 0;
        while (m.find()) {
            String original = m.group();
            String token = "__MB_PH_" + (idx++) + "__";
            tokenMap.put(token, original);
            m.appendReplacement(sb, token);
        }
        m.appendTail(sb);
        return new Result(sb.toString(), tokenMap);
    }

    public static String restore(String sql, Map<String, String> tokenMap) {
        String out = sql;
        for (Map.Entry<String, String> e : tokenMap.entrySet()) {
            out = out.replace(e.getKey(), e.getValue());
        }
        return out;
    }

    public static class Result {
        private final String masked;
        private final Map<String, String> tokenMap;
        public Result(String masked, Map<String, String> tokenMap) {
            this.masked = masked;
            this.tokenMap = tokenMap;
        }
        public String getMasked() { return masked; }
        public Map<String, String> getTokenMap() { return tokenMap; }
    }
}
