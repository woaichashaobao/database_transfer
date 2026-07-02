package com.wwc.dbtransfer.config;

import java.util.List;
import java.util.Map;

/**
 * 各数据库保留字集合（对应 keywords.yaml）。
 * @author wangwenchang
 */
public class KeywordRule {
    /** key: 数据库(小写)，value: 保留字列表(大写) */
    private Map<String, List<String>> keywords;

    public Map<String, List<String>> getKeywords() { return keywords; }
    public void setKeywords(Map<String, List<String>> keywords) { this.keywords = keywords; }
}
