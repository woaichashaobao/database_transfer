package com.wwc.dbtransfer.config;

import java.util.Map;

/**
 * 函数映射规则（对应 functions-<db>.yaml）。
 * @author wangwenchang
 */
public class FunctionRule {
    private String database;
    /** key: "to-<target>"，value: 源函数(大写, 如 NOW()) -> 目标函数模板 */
    private Map<String, Map<String, String>> mappings;

    public String getDatabase() { return database; }
    public void setDatabase(String database) { this.database = database; }
    public Map<String, Map<String, String>> getMappings() { return mappings; }
    public void setMappings(Map<String, Map<String, String>> mappings) { this.mappings = mappings; }
}
