package com.wwc.dbtransfer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import javax.annotation.PostConstruct;
import java.io.InputStream;
import java.util.*;

/**
 * 加载并缓存转换规则配置。
 * @author wangwenchang
 */
@Component
public class RuleConfigLoader {

    @Value("${app.rules-dir:classpath:/rules/}")
    private String rulesDir;

    private final Map<DatabaseType, DataTypeRule> dataTypeRules = new EnumMap<>(DatabaseType.class);
    private final Map<DatabaseType, FunctionRule> functionRules = new EnumMap<>(DatabaseType.class);
    private final Map<DatabaseType, Set<String>> keywordSets = new EnumMap<>(DatabaseType.class);

    @PostConstruct
    public void init() {
        Yaml yaml = new Yaml();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        try {
            // 数据类型
            for (DatabaseType db : DatabaseType.values()) {
                Resource res = resolver.getResource(rulesDir + "datatypes-" + db.name().toLowerCase() + ".yaml");
                if (res.exists()) {
                    try (InputStream in = res.getInputStream()) {
                        DataTypeRule rule = yaml.loadAs(in, DataTypeRule.class);
                        dataTypeRules.put(db, rule);
                    }
                }
                Resource fres = resolver.getResource(rulesDir + "functions-" + db.name().toLowerCase() + ".yaml");
                if (fres.exists()) {
                    try (InputStream in = fres.getInputStream()) {
                        FunctionRule rule = yaml.loadAs(in, FunctionRule.class);
                        functionRules.put(db, rule);
                    }
                }
            }
            // 保留字
            Resource kres = resolver.getResource(rulesDir + "keywords.yaml");
            if (kres.exists()) {
                try (InputStream in = kres.getInputStream()) {
                    KeywordRule rule = yaml.loadAs(in, KeywordRule.class);
                    if (rule != null && rule.getKeywords() != null) {
                        rule.getKeywords().forEach((k, v) -> {
                            DatabaseType db = DatabaseType.valueOf(k.toUpperCase());
                            keywordSets.put(db, new HashSet<>(v));
                        });
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("加载转换规则失败", e);
        }
    }

    public DataTypeRule getDataTypeRule(DatabaseType source) { return dataTypeRules.get(source); }
    public FunctionRule getFunctionRule(DatabaseType source) { return functionRules.get(source); }
    public Set<String> getKeywords(DatabaseType target) { return keywordSets.getOrDefault(target, Collections.emptySet()); }

    public String mapDataType(DatabaseType source, DatabaseType target, String sourceType) {
        if (sourceType == null) return null;
        DataTypeRule rule = dataTypeRules.get(source);
        if (rule == null) return null;
        Map<String, String> sub = rule.getMappings() == null ? null : rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return null;
        return sub.get(sourceType.toUpperCase());
    }

    public String mapFunction(DatabaseType source, DatabaseType target, String sourceFunc) {
        if (sourceFunc == null) return null;
        FunctionRule rule = functionRules.get(source);
        if (rule == null) return null;
        Map<String, String> sub = rule.getMappings() == null ? null : rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return null;
        return sub.get(sourceFunc.toUpperCase());
    }
}
