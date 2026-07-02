package com.wwc.dbtransfer.config;

import java.util.Map;

/**
 * 数据类型映射规则（对应 datatypes-<db>.yaml）。
 * @author wangwenchang
 */
public class DataTypeRule {
    private String database;
    /** key: "to-<target>"，value: 源类型(大写) -> 目标类型 */
    private Map<String, Map<String, String>> mappings;

    public String getDatabase() { return database; }
    public void setDatabase(String database) { this.database = database; }
    public Map<String, Map<String, String>> getMappings() { return mappings; }
    public void setMappings(Map<String, Map<String, String>> mappings) { this.mappings = mappings; }
}
