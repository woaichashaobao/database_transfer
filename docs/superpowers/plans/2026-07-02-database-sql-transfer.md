# 数据库 SQL 转换工具 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建一个 JavaFX 桌面小工具，将 MyBatis mapper.xml 中的 SQL 在 MySQL / PostgreSQL / Oracle / 达梦(DM) / openGauss 五种数据库语法间批量互转。

**Architecture:** 配置文件驱动映射规则（数据类型/函数/保留字）+ Druid SQL Parser 的 AST 解析处理复杂语法（分页/序列）。分层：parser（解析）→ converter（转换，每类一个）→ service（编排）→ ui（JavaFX 交互）。SpringBoot 管理依赖注入与配置加载，非 Web。

**Tech Stack:** JDK 8（自带 JavaFX）、Maven 3.9.3、SpringBoot 2.7.18、阿里 Druid SQL Parser 1.2.20、SnakeYAML（SpringBoot 自带）、JUnit5 + AssertJ。

## Global Constraints

- JDK 8 编译运行，`<maven.compiler.source/.target>` 均为 1.8；JavaFX 用 JDK 自带，pom 不引 JavaFX 依赖。
- 本机 Maven：`D:\enviroment\maven\apache-maven-3.9.3`，本地仓库 `D:\enviroment\repository`。
- 新建 Java 类 author 标注 `wangwenchang`。
- Druid 版本 `1.2.20`；SpringBoot 版本 `2.7.18`。
- openGauss 方言解析复用 PostgreSQL 解析器（`PGStatementParser`，语法兼容），dbType 字符串用 `"opengauss"` 输出时按 PG 规则。
- 安全红线：禁止 `git push` 到 GitHub（远端 origin 指向 github.com）；仅本地 commit。
- 所有新生成文件自动 `git add` 到暂存区。

## File Structure

```
database_transfer/
├── pom.xml
├── src/main/java/com/wwc/dbtransfer/
│   ├── DbTransferApplication.java
│   ├── config/
│   │   ├── DatabaseType.java
│   │   ├── DataTypeRule.java
│   │   ├── FunctionRule.java
│   │   ├── KeywordRule.java
│   │   └── RuleConfigLoader.java
│   ├── parser/
│   │   ├── SqlAstParser.java
│   │   ├── MyBatisPlaceholderReplacer.java
│   │   └── MapperXmlParser.java
│   ├── converter/
│   │   ├── SqlConverter.java
│   │   ├── DataTypeConverter.java
│   │   ├── FunctionConverter.java
│   │   ├── PaginationConverter.java
│   │   ├── SequenceConverter.java
│   │   └── KeywordConverter.java
│   ├── model/
│   │   ├── SqlSegment.java
│   │   ├── ConvertResult.java
│   │   └── ConvertReport.java
│   ├── service/
│   │   └── TransferService.java
│   └── ui/
│       ├── MainApp.java
│       ├── MainController.java
│       └── PreviewController.java
├── src/main/resources/
│   ├── application.yml
│   ├── rules/
│   │   ├── datatypes-mysql.yaml
│   │   ├── datatypes-postgresql.yaml
│   │   ├── datatypes-oracle.yaml
│   │   ├── datatypes-dm.yaml
│   │   ├── datatypes-opengauss.yaml
│   │   ├── functions-mysql.yaml
│   │   ├── functions-postgresql.yaml
│   │   ├── functions-oracle.yaml
│   │   ├── functions-dm.yaml
│   │   ├── functions-opengauss.yaml
│   │   └── keywords.yaml
│   └── fxml/
│       ├── main.fxml
│       └── preview.fxml
└── src/test/java/com/wwc/dbtransfer/
    ├── converter/{DataTypeConverterTest,FunctionConverterTest,...}
    └── resources/mapper-samples/
```

---

### Task 1: 项目脚手架与 SpringBoot+JavaFX 启动

**Files:**
- Create: `pom.xml`
- Create: `src/main/java/com/wwc/dbtransfer/DbTransferApplication.java`
- Create: `src/main/resources/application.yml`

**Interfaces:**
- Produces: 可运行的 SpringBoot 非 Web 应用入口 `DbTransferApplication.main()`，后续 GUI 任务在此启动 JavaFX。

- [ ] **Step 1: 创建 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>com.wwc</groupId>
    <artifactId>database-transfer</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>2.7.18</version>
    </parent>

    <properties>
        <java.version>1.8</java.version>
        <maven.compiler.source>1.8</maven.compiler.source>
        <maven.compiler.target>1.8</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <druid.version>1.2.20</druid.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <!-- Druid SQL Parser（含 mysql/oracle/postgresql/dm 方言） -->
        <dependency>
            <groupId>com.alibaba</groupId>
            <artifactId>druid</artifactId>
            <version>${druid.version}</version>
        </dependency>
        <!-- YAML 解析（spring-boot-starter 传递依赖 snakeyaml，此处显式声明保险） -->
        <dependency>
            <groupId>org.yaml</groupId>
            <artifactId>snakeyaml</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-shade-plugin</artifactId>
                <version>3.5.1</version>
                <executions>
                    <execution>
                        <phase>package</phase>
                        <goals><goal>shade</goal></goals>
                        <configuration>
                            <createDependencyReducedPom>false</createDependencyReducedPom>
                            <transformers>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ManifestResourceTransformer">
                                    <mainClass>com.wwc.dbtransfer.DbTransferApplication</mainClass>
                                </transformer>
                                <transformer implementation="org.apache.maven.plugins.shade.resource.ServicesResourceTransformer"/>
                            </transformers>
                        </configuration>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建启动类**

```java
package com.wwc.dbtransfer;

import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 数据库 SQL 转换工具启动类。
 * SpringBoot 非 Web，启动后交由 JavaFX 接管 UI。
 *
 * @author wangwenchang
 */
@SpringBootApplication
public class DbTransferApplication {

    private static ConfigurableApplicationContext springContext;

    public static void main(String[] args) {
        springContext = org.springframework.boot.SpringApplication.run(DbTransferApplication.class, args);
        // JavaFX 在 Task 16 的 MainApp 中实现 Application，此处先占位打印
        System.out.println("SpringBoot 启动完成，待接入 JavaFX UI（Task 16）。");
    }

    public static ConfigurableApplicationContext getSpringContext() {
        return springContext;
    }
}
```

- [ ] **Step 3: 创建 application.yml**

```yaml
spring:
  main:
    web-application-type: none
    banner-mode: off
app:
  rules-dir: classpath:/rules/
```

- [ ] **Step 4: 编译验证**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean compile`
Expected: BUILD SUCCESS。

- [ ] **Step 5: Commit**

```bash
git add pom.xml src/main/java/com/wwc/dbtransfer/DbTransferApplication.java src/main/resources/application.yml
git commit -m "feat: 项目脚手架与SpringBoot启动"
```

---

### Task 2: DatabaseType 枚举

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/config/DatabaseType.java`

**Interfaces:**
- Produces: `DatabaseType` 枚举，含 `MYSQL/POSTGRESQL/ORACLE/DM/OPENGAUSS`，提供 `getDruidDbType()`（返回 Druid 识别的 dbType 字符串）与 `displayName()`。后续所有任务用此枚举标识源/目标库。

- [ ] **Step 1: 编写枚举**

```java
package com.wwc.dbtransfer.config;

/**
 * 支持的数据库类型。
 * @author wangwenchang
 */
public enum DatabaseType {
    MYSQL("MySQL", "mysql"),
    POSTGRESQL("PostgreSQL", "postgresql"),
    ORACLE("Oracle", "oracle"),
    DM("达梦(DM)", "dm"),
    OPENGAUSS("openGauss", "opengauss");

    private final String displayName;
    private final String druidDbType;

    DatabaseType(String displayName, String druidDbType) {
        this.displayName = displayName;
        this.druidDbType = druidDbType;
    }

    public String displayName() { return displayName; }
    /** Druid SQLUtils 识别的 dbType 字符串；openGauss 复用 postgresql 解析器，但输出按 opengauss。 */
    public String getDruidDbType() { return druidDbType; }
}
```

- [ ] **Step 2: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/config/DatabaseType.java
git commit -m "feat: 添加DatabaseType枚举"
```

---

### Task 3: 转换规则模型类

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/config/DataTypeRule.java`
- Create: `src/main/java/com/wwc/dbtransfer/config/FunctionRule.java`
- Create: `src/main/java/com/wwc/dbtransfer/config/KeywordRule.java`

**Interfaces:**
- Produces: 三个 POJO，供 SnakeYAML 反序列化。
  - `DataTypeRule`: `String database; Map<String, Map<String,String>> mappings;`（mappings key 形如 `to-postgresql`，内层 key=源类型大写，value=目标类型）。
  - `FunctionRule`: `String database; Map<String, Map<String,String>> mappings;`（key=函数名大写如 `NOW()`，value=目标函数模板）。
  - `KeywordRule`: `Map<String, List<String>>` 的封装，`Map<String, List<String>> keywords;`（key=数据库名小写）。

- [ ] **Step 1: 编写 DataTypeRule**

```java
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
```

- [ ] **Step 2: 编写 FunctionRule**

```java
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
```

- [ ] **Step 3: 编写 KeywordRule**

```java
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
```

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/config/
git commit -m "feat: 转换规则模型类"
```

---

### Task 4: RuleConfigLoader 规则加载器

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/config/RuleConfigLoader.java`
- Test: `src/test/java/com/wwc/dbtransfer/config/RuleConfigLoaderTest.java`
- Test resource: `src/test/resources/rules/datatypes-mysql.yaml`

**Interfaces:**
- Consumes: `DatabaseType`, 三个规则 POJO。
- Produces: Spring `@Component`，方法：
  - `DataTypeRule getDataTypeRule(DatabaseType source)`
  - `FunctionRule getFunctionRule(DatabaseType source)`
  - `Set<String> getKeywords(DatabaseType target)`
  - `String mapDataType(DatabaseType source, DatabaseType target, String sourceType)`
  - `String mapFunction(DatabaseType source, DatabaseType target, String sourceFunc)`
  加载目录由 `app.rules-dir` 配置（默认 `classpath:/rules/`），实现按 `datatypes-<db>.yaml` / `functions-<db>.yaml` / `keywords.yaml` 加载，缓存到内存 Map。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RuleConfigLoaderTest {

    @Autowired
    private RuleConfigLoader loader;

    @Test
    void mapDataType_mysql_to_postgresql() {
        String mapped = loader.mapDataType(DatabaseType.MYSQL, DatabaseType.POSTGRESQL, "DATETIME");
        assertThat(mapped).isEqualTo("TIMESTAMP");
    }

    @Test
    void mapFunction_mysql_to_oracle() {
        String mapped = loader.mapFunction(DatabaseType.MYSQL, DatabaseType.ORACLE, "NOW()");
        assertThat(mapped).isEqualTo("SYSDATE");
    }

    @Test
    void unknownType_returnsNull() {
        assertThat(loader.mapDataType(DatabaseType.MYSQL, DatabaseType.POSTGRESQL, "FOO_BAR")).isNull();
    }
}
```

- [ ] **Step 2: 准备测试用配置**（实际规则文件在 Task 5 完整创建，此处放最小可加载版本到 `src/main/resources/rules/`，测试直接加载主资源）

先创建 `src/main/resources/rules/datatypes-mysql.yaml`（Task 5 会补全其余）：

```yaml
database: mysql
mappings:
  to-postgresql:
    TINYINT: SMALLINT
    INT: INTEGER
    BIGINT: BIGINT
    DATETIME: TIMESTAMP
    TEXT: TEXT
```

`src/main/resources/rules/functions-mysql.yaml`:

```yaml
database: mysql
mappings:
  to-oracle:
    NOW(): SYSDATE
    IFNULL(a,b): NVL(a,b)
```

`src/main/resources/rules/keywords.yaml`:

```yaml
mysql: [ADD, ALL, ALTER, DESC, LIMIT]
postgresql: [ALL, ANALYSE, DESC, LIMIT, USER]
oracle: [ACCESS, ADD, DESC, DATE, LEVEL]
dm: [ADD, DESC, DATE, LIMIT]
opengauss: [ALL, ANALYSE, DESC, LIMIT, USER]
```

- [ ] **Step 3: 运行测试确认失败**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=RuleConfigLoaderTest test`
Expected: FAIL（RuleConfigLoader 不存在）。

- [ ] **Step 4: 实现 RuleConfigLoader**

```java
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
        DataTypeRule rule = dataTypeRules.get(source);
        if (rule == null) return null;
        Map<String, String> sub = rule.getMappings() == null ? null : rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return null;
        return sub.get(sourceType.toUpperCase());
    }

    public String mapFunction(DatabaseType source, DatabaseType target, String sourceFunc) {
        FunctionRule rule = functionRules.get(source);
        if (rule == null) return null;
        Map<String, String> sub = rule.getMappings() == null ? null : rule.getMappings().get("to-" + target.name().toLowerCase());
        if (sub == null) return null;
        return sub.get(sourceFunc.toUpperCase());
    }
}
```

- [ ] **Step 5: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=RuleConfigLoaderTest test`
Expected: PASS。

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/config/RuleConfigLoader.java src/test/java/com/wwc/dbtransfer/config/RuleConfigLoaderTest.java src/main/resources/rules/
git commit -m "feat: RuleConfigLoader规则加载器"
```

---

### Task 5: 补全全部规则配置文件

**Files:**
- Modify/Create: `src/main/resources/rules/datatypes-*.yaml`（5个）、`functions-*.yaml`（5个）、`keywords.yaml`

**Interfaces:**
- Produces: 5 种数据库两两映射的完整数据类型/函数规则 + 保留字集合，供 RuleConfigLoader 加载。

- [ ] **Step 1: 创建 datatypes-postgresql.yaml**

```yaml
database: postgresql
mappings:
  to-mysql:
    INTEGER: INT
    SMALLINT: SMALLINT
    TIMESTAMP: DATETIME
    SERIAL: INT AUTO_INCREMENT
    TEXT: TEXT
    CLOB: TEXT
  to-oracle:
    INTEGER: NUMBER(10)
    TIMESTAMP: TIMESTAMP
    TEXT: CLOB
    SERIAL: NUMBER(10)
  to-dm:
    INTEGER: INT
    TIMESTAMP: TIMESTAMP
    TEXT: TEXT
  to-opengauss:
    INTEGER: INTEGER
    TIMESTAMP: TIMESTAMP
```

- [ ] **Step 2: 创建 datatypes-oracle.yaml**

```yaml
database: oracle
mappings:
  to-mysql:
    NUMBER(10): INT
    NUMBER(19): BIGINT
    DATE: DATETIME
    CLOB: TEXT
    VARCHAR2: VARCHAR
  to-postgresql:
    NUMBER(10): INTEGER
    NUMBER(19): BIGINT
    DATE: TIMESTAMP
    CLOB: TEXT
    VARCHAR2: VARCHAR
  to-dm:
    NUMBER(10): INT
    DATE: TIMESTAMP
    CLOB: TEXT
  to-opengauss:
    NUMBER(10): INTEGER
    DATE: TIMESTAMP
    CLOB: TEXT
```

- [ ] **Step 3: 创建 datatypes-dm.yaml**

```yaml
database: dm
mappings:
  to-mysql:
    INT: INT
    BIGINT: BIGINT
    TIMESTAMP: DATETIME
    TEXT: TEXT
    CLOB: TEXT
  to-postgresql:
    INT: INTEGER
    TIMESTAMP: TIMESTAMP
    TEXT: TEXT
  to-oracle:
    INT: NUMBER(10)
    TIMESTAMP: DATE
    CLOB: CLOB
  to-opengauss:
    INT: INTEGER
    TIMESTAMP: TIMESTAMP
```

- [ ] **Step 4: 创建 datatypes-opengauss.yaml**

```yaml
database: opengauss
mappings:
  to-mysql:
    INTEGER: INT
    TIMESTAMP: DATETIME
    TEXT: TEXT
    SERIAL: INT AUTO_INCREMENT
  to-postgresql:
    INTEGER: INTEGER
    TIMESTAMP: TIMESTAMP
    SERIAL: SERIAL
  to-oracle:
    INTEGER: NUMBER(10)
    TIMESTAMP: TIMESTAMP
    TEXT: CLOB
  to-dm:
    INTEGER: INT
    TIMESTAMP: TIMESTAMP
```

- [ ] **Step 5: 创建 functions-postgresql.yaml**

```yaml
database: postgresql
mappings:
  to-mysql:
    CURRENT_TIMESTAMP: NOW()
    COALESCE(a,b): IFNULL(a,b)
    TO_CHAR(d,f): DATE_FORMAT(d,f)
  to-oracle:
    CURRENT_TIMESTAMP: SYSDATE
    COALESCE(a,b): NVL(a,b)
  to-dm:
    CURRENT_TIMESTAMP: NOW()
    COALESCE(a,b): COALESCE(a,b)
  to-opengauss:
    CURRENT_TIMESTAMP: CURRENT_TIMESTAMP
```

- [ ] **Step 6: 创建 functions-oracle.yaml**

```yaml
database: oracle
mappings:
  to-mysql:
    SYSDATE: NOW()
    NVL(a,b): IFNULL(a,b)
    TO_CHAR(d,f): DATE_FORMAT(d,f)
  to-postgresql:
    SYSDATE: CURRENT_TIMESTAMP
    NVL(a,b): COALESCE(a,b)
    TO_CHAR(d,f): TO_CHAR(d,f)
  to-dm:
    SYSDATE: NOW()
    NVL(a,b): NVL(a,b)
  to-opengauss:
    SYSDATE: CURRENT_TIMESTAMP
    NVL(a,b): COALESCE(a,b)
```

- [ ] **Step 7: 创建 functions-dm.yaml**

```yaml
database: dm
mappings:
  to-mysql:
    NOW(): NOW()
    NVL(a,b): IFNULL(a,b)
  to-postgresql:
    NOW(): CURRENT_TIMESTAMP
    NVL(a,b): COALESCE(a,b)
  to-oracle:
    NOW(): SYSDATE
    NVL(a,b): NVL(a,b)
  to-opengauss:
    NOW(): CURRENT_TIMESTAMP
```

- [ ] **Step 8: 创建 functions-opengauss.yaml**

```yaml
database: opengauss
mappings:
  to-mysql:
    CURRENT_TIMESTAMP: NOW()
    COALESCE(a,b): IFNULL(a,b)
  to-postgresql:
    CURRENT_TIMESTAMP: CURRENT_TIMESTAMP
    COALESCE(a,b): COALESCE(a,b)
  to-oracle:
    CURRENT_TIMESTAMP: SYSDATE
    COALESCE(a,b): NVL(a,b)
  to-dm:
    CURRENT_TIMESTAMP: NOW()
```

- [ ] **Step 9: 补全 datatypes-mysql.yaml**（其余目标库）

```yaml
database: mysql
mappings:
  to-postgresql:
    TINYINT: SMALLINT
    INT: INTEGER
    BIGINT: BIGINT
    DATETIME: TIMESTAMP
    TEXT: TEXT
    VARCHAR: VARCHAR
  to-oracle:
    INT: NUMBER(10)
    BIGINT: NUMBER(19)
    DATETIME: DATE
    TEXT: CLOB
    VARCHAR: VARCHAR2
  to-dm:
    INT: INT
    BIGINT: BIGINT
    DATETIME: TIMESTAMP
    TEXT: TEXT
  to-opengauss:
    INT: INTEGER
    BIGINT: BIGINT
    DATETIME: TIMESTAMP
    TEXT: TEXT
```

- [ ] **Step 10: 补全 functions-mysql.yaml**

```yaml
database: mysql
mappings:
  to-postgresql:
    NOW(): CURRENT_TIMESTAMP
    IFNULL(a,b): COALESCE(a,b)
    DATE_FORMAT(d,f): TO_CHAR(d,f)
  to-oracle:
    NOW(): SYSDATE
    IFNULL(a,b): NVL(a,b)
    DATE_FORMAT(d,f): TO_CHAR(d,f)
  to-dm:
    NOW(): NOW()
    IFNULL(a,b): NVL(a,b)
  to-opengauss:
    NOW(): CURRENT_TIMESTAMP
    IFNULL(a,b): COALESCE(a,b)
```

- [ ] **Step 11: 验证加载**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=RuleConfigLoaderTest test`
Expected: PASS（所有规则文件可加载）。

- [ ] **Step 12: Commit**

```bash
git add src/main/resources/rules/
git commit -m "feat: 补全全部数据库转换规则配置"
```

---

### Task 6: SqlAstParser Druid 解析封装

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/parser/SqlAstParser.java`
- Test: `src/test/java/com/wwc/dbtransfer/parser/SqlAstParserTest.java`

**Interfaces:**
- Produces: `SqlAstParser`（静态工具类，无状态）
  - `List<SQLStatement> parse(String sql, DatabaseType db)` —— 按源库方言解析为 AST
  - `String toSqlString(List<SQLStatement> stmts, DatabaseType db)` —— 按目标库方言输出 SQL 字符串
  解析失败抛 `SqlParseException`（自定义 RuntimeException）。
- 内部用 `com.alibaba.druid.sql.SQLUtils.parseStatements(sql, dbType)` 与 `SQLUtils.toSQLString(stmts, dbType)`。openGauss 解析用 `"postgresql"`，输出用 `"opengauss"`。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.parser;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SqlAstParserTest {

    @Test
    void parse_and_reserialize_mysql() {
        List<SQLStatement> stmts = SqlAstParser.parse("SELECT * FROM user WHERE id = 1", DatabaseType.MYSQL);
        assertThat(stmts).hasSize(1);
        String out = SqlAstParser.toSqlString(stmts, DatabaseType.MYSQL);
        assertThat(out).contains("SELECT").contains("user");
    }

    @Test
    void parse_invalid_throws() {
        assertThatThrownBy(() -> SqlAstParser.parse("SELECT FROM @@@@", DatabaseType.MYSQL))
                .isInstanceOf(SqlParseException.class);
    }
}
```

- [ ] **Step 2: 创建异常类 SqlParseException**

```java
package com.wwc.dbtransfer.parser;

/**
 * SQL 解析异常。
 * @author wangwenchang
 */
public class SqlParseException extends RuntimeException {
    public SqlParseException(String message, Throwable cause) { super(message, cause); }
}
```

- [ ] **Step 3: 实现 SqlAstParser**

```java
package com.wwc.dbtransfer.parser;

import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.wwc.dbtransfer.config.DatabaseType;

import java.util.List;

/**
 * Druid SQL 解析/输出封装。
 * @author wangwenchang
 */
public final class SqlAstParser {

    private SqlAstParser() {}

    /** 按源库方言解析；openGauss 复用 postgresql 解析器。 */
    public static List<SQLStatement> parse(String sql, DatabaseType db) {
        try {
            String dbType = db == DatabaseType.OPENGAUSS ? "postgresql" : db.getDruidDbType();
            return SQLUtils.parseStatements(sql, dbType);
        } catch (Exception e) {
            throw new SqlParseException("SQL解析失败[" + db + "]: " + e.getMessage(), e);
        }
    }

    /** 按目标库方言输出。 */
    public static String toSqlString(List<SQLStatement> stmts, DatabaseType db) {
        String dbType = db == DatabaseType.OPENGAUSS ? "postgresql" : db.getDruidDbType();
        return SQLUtils.toSQLString(stmts, dbType).trim();
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=SqlAstParserTest test`
Expected: PASS。

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/parser/ src/test/java/com/wwc/dbtransfer/parser/
git commit -m "feat: SqlAstParser Druid解析封装"
```

---

### Task 7: MyBatisPlaceholderReplacer 占位符处理

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/parser/MyBatisPlaceholderReplacer.java`
- Test: `src/test/java/com/wwc/dbtransfer/parser/MyBatisPlaceholderReplacerTest.java`

**Interfaces:**
- Produces: `MyBatisPlaceholderReplacer`（无状态工具类）
  - `String mask(String sql)` —— 将 `#{...}` 与 `${...}` 替换为形如 `__MB_PH_0__` 的占位令牌，记录映射
  - `String restore(String sql, Map<String,String> tokenToOriginal)` —— 还原占位令牌为原始内容
  内部用正则 `\#\{[^}]*\}` 与 `\$\{[^}]*\}`。Druid 无法解析 MyBatis 占位符，转换前必须先 mask。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.parser;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MyBatisPlaceholderReplacerTest {

    @Test
    void mask_and_restore_hash() {
        String sql = "SELECT * FROM user WHERE id = #{id} AND name = #{name}";
        MyBatisPlaceholderReplacer.Result r = MyBatisPlaceholderReplacer.mask(sql);
        assertThat(r.getMasked()).doesNotContain("#{id}");
        String restored = MyBatisPlaceholderReplacer.restore(r.getMasked(), r.getTokenMap());
        assertThat(restored).isEqualTo(sql);
    }

    @Test
    void mask_dollar_placeholder() {
        String sql = "SELECT * FROM ${tableName}";
        MyBatisPlaceholderReplacer.Result r = MyBatisPlaceholderReplacer.mask(sql);
        assertThat(r.getMasked()).doesNotContain("${tableName}");
        assertThat(MyBatisPlaceholderReplacer.restore(r.getMasked(), r.getTokenMap())).isEqualTo(sql);
    }
}
```

- [ ] **Step 2: 实现 MyBatisPlaceholderReplacer**

```java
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
```

- [ ] **Step 3: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=MyBatisPlaceholderReplacerTest test`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/parser/MyBatisPlaceholderReplacer.java src/test/java/com/wwc/dbtransfer/parser/MyBatisPlaceholderReplacerTest.java
git commit -m "feat: MyBatis占位符mask/restore"
```

---

### Task 8: 数据模型类

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/model/SqlSegment.java`
- Create: `src/main/java/com/wwc/dbtransfer/model/ConvertResult.java`
- Create: `src/main/java/com/wwc/dbtransfer/model/ConvertReport.java`

**Interfaces:**
- Produces:
  - `SqlSegment`: `String id; String tag; String originalSql; String convertedSql;`（tag 为 select/insert/update/delete/sql）
  - `ConvertResult`: `String fileName; List<SqlSegment> segments; Status status; String message;` 枚举 `Status { SUCCESS, PARTIAL, FAILED }`
  - `ConvertReport`: `List<ConvertResult> results; int totalSegments(); int successCount(); int partialCount(); int failedCount();`

- [ ] **Step 1: 编写 SqlSegment**

```java
package com.wwc.dbtransfer.model;

/**
 * mapper.xml 中的一段 SQL。
 * @author wangwenchang
 */
public class SqlSegment {
    private final String id;
    private final String tag;
    private final String originalSql;
    private String convertedSql;

    public SqlSegment(String id, String tag, String originalSql) {
        this.id = id;
        this.tag = tag;
        this.originalSql = originalSql;
    }

    public String getId() { return id; }
    public String getTag() { return tag; }
    public String getOriginalSql() { return originalSql; }
    public String getConvertedSql() { return convertedSql; }
    public void setConvertedSql(String convertedSql) { this.convertedSql = convertedSql; }
}
```

- [ ] **Step 2: 编写 ConvertResult**

```java
package com.wwc.dbtransfer.model;

import java.util.List;

/**
 * 单个 mapper.xml 的转换结果。
 * @author wangwenchang
 */
public class ConvertResult {

    public enum Status { SUCCESS, PARTIAL, FAILED }

    private final String fileName;
    private final List<SqlSegment> segments;
    private Status status = Status.SUCCESS;
    private String message;

    public ConvertResult(String fileName, List<SqlSegment> segments) {
        this.fileName = fileName;
        this.segments = segments;
    }

    public String getFileName() { return fileName; }
    public List<SqlSegment> getSegments() { return segments; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
```

- [ ] **Step 3: 编写 ConvertReport**

```java
package com.wwc.dbtransfer.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 整体转换报告。
 * @author wangwenchang
 */
public class ConvertReport {
    private final List<ConvertResult> results = new ArrayList<>();

    public List<ConvertResult> getResults() { return results; }
    public void addResult(ConvertResult r) { results.add(r); }

    public int totalSegments() {
        return results.stream().mapToInt(r -> r.getSegments().size()).sum();
    }
    public int successCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.SUCCESS).count(); }
    public int partialCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.PARTIAL).count(); }
    public int failedCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.FAILED).count(); }
}
```

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/model/
git commit -m "feat: 转换数据模型"
```

---

### Task 9: FunctionConverter 函数转换

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/converter/FunctionConverter.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/FunctionConverterTest.java`

**Interfaces:**
- Consumes: `RuleConfigLoader`, `SqlAstParser`.
- Produces: Spring `@Component` `FunctionConverter`：
  - `String convert(String sql, DatabaseType source, DatabaseType target)` —— 遍历源库函数映射表，对 sql 做大小写不敏感的函数名替换（按函数名出现在 sql 中即替换为目标模板，参数原样保留括号内容）。
  实现策略：对配置表中每个 `源函数(参数列表)` → `目标函数(参数列表)`，按「函数名 + (」做正则替换，参数部分用 `[^)]*` 捕获后拼回目标函数模板。配置 value 如 `COALESCE(a,b)` 视为模板，仅取函数名部分替换，参数透传。

  实际实现：解析 value 的函数名（`(` 之前），用正则 `(?i)\b源函数名\s*\(([^)]*)\)` 替换为 `目标函数名($1)`。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FunctionConverterTest {

    @Autowired
    private FunctionConverter converter;

    @Test
    void convert_now_mysql_to_oracle() {
        String out = converter.convert("SELECT NOW() FROM dual", DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("SYSDATE").doesNotContain("NOW()");
    }

    @Test
    void convert_ifnull_with_args() {
        String out = converter.convert("SELECT IFNULL(a, b) FROM t", DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("COALESCE(a, b)").doesNotContain("IFNULL");
    }
}
```

- [ ] **Step 2: 实现 FunctionConverter**

```java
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
```

- [ ] **Step 3: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=FunctionConverterTest test`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/converter/FunctionConverter.java src/test/java/com/wwc/dbtransfer/converter/FunctionConverterTest.java
git commit -m "feat: FunctionConverter函数转换"
```

---

### Task 10: DataTypeConverter 数据类型转换

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/converter/DataTypeConverter.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/DataTypeConverterTest.java`

**Interfaces:**
- Consumes: `RuleConfigLoader`, `SqlAstParser`.
- Produces: Spring `@Component` `DataTypeConverter`：
  - `String convert(String sql, DatabaseType source, DatabaseType target)` —— 解析 SQL，遍历 AST 中的 `SQLDataType` 节点，查映射表替换类型名，重新输出。
  使用 `SQLStatement.accept(SQLASTVisitor)`，对 `SQLDataTypeImpl` 节点做 `visit`，将 `getName()` 替换为映射后的类型名。保留长度/精度参数（如 `NUMBER(10)` 映射键需匹配）。

  实现策略（务实）：因 Druid 的 `SQLDataType` 修改 name 后 toString 行为受 dbType 影响，本转换采用「先 AST 提取所有类型字面量 token，再用正则按映射替换」的混合方式：从规则表取出源→目标类型对，对 sql 中出现的源类型（带可选长度）做大小写不敏感的词边界替换。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DataTypeConverterTest {

    @Autowired
    private DataTypeConverter converter;

    @Test
    void convert_datetime_mysql_to_pg() {
        String out = converter.convert("CREATE TABLE t (create_time DATETIME)", DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("TIMESTAMP").doesNotContain("DATETIME");
    }

    @Test
    void convert_text_mysql_to_oracle() {
        String out = converter.convert("CREATE TABLE t (content TEXT)", DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("CLOB");
    }
}
```

- [ ] **Step 2: 实现 DataTypeConverter**

```java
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
```

- [ ] **Step 3: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=DataTypeConverterTest test`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/converter/DataTypeConverter.java src/test/java/com/wwc/dbtransfer/converter/DataTypeConverterTest.java
git commit -m "feat: DataTypeConverter数据类型转换"
```

---

### Task 11: PaginationConverter 分页转换

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/converter/PaginationConverter.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/PaginationConverterTest.java`

**Interfaces:**
- Consumes: `DatabaseType`.
- Produces: Spring `@Component` `PaginationConverter`：
  - `String convert(String sql, DatabaseType source, DatabaseType target)` —— 规范化分页语法到目标库：
    - 源含 `LIMIT n OFFSET m` 或 `LIMIT m, n`（MySQL/PG/openGauss/达梦）→ Oracle 转为 `SELECT * FROM (SELECT ROWNUM rn, t.* FROM (<原sql>) t WHERE ROWNUM <= n) WHERE rn > m`；其余目标保留 `LIMIT/OFFSET`。
    - 源含 `ROWNUM <= n`（Oracle）→ MySQL/PG/openGauss/达梦 转为 `LIMIT n`；保留 Oracle 目标原样。
  无状态，基于正则识别 LIMIT/ROWNUM 模式。复杂嵌套分页标记为 PARTIAL（在 SqlConverter 层判定）。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationConverterTest {

    private final PaginationConverter converter = new PaginationConverter();

    @Test
    void limit_offset_mysql_to_oracle() {
        String sql = "SELECT * FROM user LIMIT 10 OFFSET 20";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.ORACLE);
        assertThat(out).contains("ROWNUM").doesNotContain("LIMIT");
    }

    @Test
    void limit_mysql_to_pg_kept() {
        String sql = "SELECT * FROM user LIMIT 10";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("LIMIT 10");
    }

    @Test
    void rownum_oracle_to_mysql() {
        String sql = "SELECT * FROM user WHERE ROWNUM <= 10";
        String out = converter.convert(sql, DatabaseType.ORACLE, DatabaseType.MYSQL);
        assertThat(out).contains("LIMIT").doesNotContain("ROWNUM");
    }
}
```

- [ ] **Step 2: 实现 PaginationConverter**

```java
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
```

- [ ] **Step 3: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=PaginationConverterTest test`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/converter/PaginationConverter.java src/test/java/com/wwc/dbtransfer/converter/PaginationConverterTest.java
git commit -m "feat: PaginationConverter分页转换"
```

---

### Task 12: SequenceConverter 与 KeywordConverter

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/converter/SequenceConverter.java`
- Create: `src/main/java/com/wwc/dbtransfer/converter/KeywordConverter.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/SequenceConverterTest.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/KeywordConverterTest.java`

**Interfaces:**
- `SequenceConverter` `@Component`：`String convert(String sql, DatabaseType source, DatabaseType target)`
  - MySQL `AUTO_INCREMENT` → PG/openGauss `SERIAL`（需将 `INT AUTO_INCREMENT` 改为 `SERIAL`）、Oracle 删除 AUTO_INCREMENT（序列另配）、达梦 `IDENTITY(1,1)`。
- `KeywordConverter` `@Component`：`String convert(String sql, DatabaseType source, DatabaseType target)`
  - 对 sql 中出现的标识符，若为目标库保留字则加双引号转义。仅处理 `FROM`/`JOIN`/`UPDATE` 后的表名、列名等裸标识符（务实：用保留字集合对 sql 中 `\b保留字\b` 出现处，若其作为标识符上下文则加引号——简化为对 SELECT 列列表与 FROM 表名中的保留字加引号）。

- [ ] **Step 1: 编写 SequenceConverter 失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SequenceConverterTest {
    private final SequenceConverter converter = new SequenceConverter();

    @Test
    void auto_increment_mysql_to_pg() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT PRIMARY KEY)";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("SERIAL").doesNotContain("AUTO_INCREMENT");
    }

    @Test
    void auto_increment_mysql_to_dm() {
        String sql = "CREATE TABLE t (id INT AUTO_INCREMENT)";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.DM);
        assertThat(out).contains("IDENTITY").doesNotContain("AUTO_INCREMENT");
    }
}
```

- [ ] **Step 2: 实现 SequenceConverter**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 序列/自增转换。
 * @author wangwenchang
 */
@Component
public class SequenceConverter {

    private static final Pattern INT_AI = Pattern.compile("(?i)\\b(?:INT|INTEGER|BIGINT|SMALLINT|TINYINT)\\s+AUTO_INCREMENT");

    public String convert(String sql, DatabaseType source, DatabaseType target) {
        if (source == target) return sql;
        if (source != DatabaseType.MYSQL) return sql;
        switch (target) {
            case POSTGRESQL:
            case OPENGAUSS:
                return INT_AI.matcher(sql).replaceAll("SERIAL");
            case DM:
                return sql.replaceAll("(?i)AUTO_INCREMENT", "IDENTITY(1,1)");
            case ORACLE:
                return sql.replaceAll("(?i)\\s+AUTO_INCREMENT", "");
            default:
                return sql;
        }
    }
}
```

- [ ] **Step 3: 编写 KeywordConverter 失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.config.RuleConfigLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class KeywordConverterTest {
    @Autowired
    private KeywordConverter converter;

    @Test
    void quote_reserved_word_desc_in_pg() {
        // DESC 是 pg 保留字，作为列名出现时加引号
        String sql = "SELECT desc FROM t";
        String out = converter.convert(sql, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(out).contains("\"desc\"");
    }
}
```

- [ ] **Step 4: 实现 KeywordConverter**

```java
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

    private static final Pattern Pattern_quote; static { Pattern_quote = null; }
    private static String Pattern_quote(String s) { return java.util.regex.Pattern.quote(s); }
}
```

> 注：上面对 `Pattern.quote` 的引用修正——直接使用 `java.util.regex.Pattern.quote(kw)`。删掉末尾的静态占位块，最终代码只保留方法体内 `Pattern.quote(kw)` 与 `Pattern.quote(s)` 调用。实现者按此清理。

- [ ] **Step 5: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=SequenceConverterTest,PaginationConverterTest,KeywordConverterTest test`
Expected: PASS。

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/converter/SequenceConverter.java src/main/java/com/wwc/dbtransfer/converter/KeywordConverter.java src/test/java/com/wwc/dbtransfer/converter/SequenceConverterTest.java src/test/java/com/wwc/dbtransfer/converter/KeywordConverterTest.java
git commit -m "feat: 序列与保留字转换器"
```

---

### Task 13: SqlConverter 转换编排

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/converter/SqlConverter.java`
- Test: `src/test/java/com/wwc/dbtransfer/converter/SqlConverterTest.java`

**Interfaces:**
- Consumes: 全部 Converter、`SqlAstParser`、`MyBatisPlaceholderReplacer`。
- Produces: Spring `@Component` `SqlConverter`：
  - `ConvertResult.Status convertSegment(SqlSegment seg, DatabaseType source, DatabaseType target)` —— 处理单段 SQL：
    1. mask 占位符
    2. 解析为 AST 验证可解析（不可解析→FAILED，保留原文，message 记录异常）
    3. 依次调用：FunctionConverter → DataTypeConverter → PaginationConverter → SequenceConverter → KeywordConverter
    4. restore 占位符
    5. 回写 `seg.setConvertedSql(...)`，返回状态（解析失败 FAILED；其余 SUCCESS）

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.SqlSegment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SqlConverterTest {
    @Autowired
    private SqlConverter converter;

    @Test
    void convert_segment_mysql_to_pg() {
        SqlSegment seg = new SqlSegment("findById", "select", "SELECT * FROM user WHERE id = #{id}");
        SqlSegment.SegStatus st = converter.convertSegment(seg, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(st).isEqualTo(SqlSegment.SegStatus.SUCCESS);
        assertThat(seg.getConvertedSql()).contains("#{id}"); // 占位符已还原
    }

    @Test
    void convert_invalid_sql_failed() {
        SqlSegment seg = new SqlSegment("bad", "select", "SELECT FROM @@@@");
        SqlSegment.SegStatus st = converter.convertSegment(seg, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(st).isEqualTo(SqlSegment.SegStatus.FAILED);
    }
}
```

> 依赖 `SqlSegment.SegStatus` 枚举（SUCCESS/FAILED）。需在 Task 8 的 SqlSegment 中补加该枚举（实现时补）。

- [ ] **Step 2: 在 SqlSegment 补加 SegStatus 枚举**

修改 `SqlSegment.java`，新增内部枚举：

```java
public enum SegStatus { SUCCESS, FAILED }
```

- [ ] **Step 3: 实现 SqlConverter**

```java
package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.SqlSegment;
import com.wwc.dbtransfer.parser.MyBatisPlaceholderReplacer;
import com.wwc.dbtransfer.parser.SqlAstParser;
import com.wwc.dbtransfer.parser.SqlParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 单段 SQL 转换编排。
 * @author wangwenchang
 */
@Component
public class SqlConverter {

    @Autowired private FunctionConverter functionConverter;
    @Autowired private DataTypeConverter dataTypeConverter;
    @Autowired private PaginationConverter paginationConverter;
    @Autowired private SequenceConverter sequenceConverter;
    @Autowired private KeywordConverter keywordConverter;

    public SqlSegment.SegStatus convertSegment(SqlSegment seg, DatabaseType source, DatabaseType target) {
        String sql = seg.getOriginalSql();
        MyBatisPlaceholderReplacer.Result masked = MyBatisPlaceholderReplacer.mask(sql);

        // 解析校验
        try {
            SqlAstParser.parse(masked.getMasked(), source);
        } catch (SqlParseException e) {
            seg.setConvertedSql(sql); // 保留原文
            return SqlSegment.SegStatus.FAILED;
        }

        String out = masked.getMasked();
        out = functionConverter.convert(out, source, target);
        out = dataTypeConverter.convert(out, source, target);
        out = paginationConverter.convert(out, source, target);
        out = sequenceConverter.convert(out, source, target);
        out = keywordConverter.convert(out, source, target);

        out = MyBatisPlaceholderReplacer.restore(out, masked.getTokenMap());
        seg.setConvertedSql(out);
        return SqlSegment.SegStatus.SUCCESS;
    }
}
```

- [ ] **Step 4: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=SqlConverterTest test`
Expected: PASS。

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/converter/SqlConverter.java src/main/java/com/wwc/dbtransfer/model/SqlSegment.java src/test/java/com/wwc/dbtransfer/converter/SqlConverterTest.java
git commit -m "feat: SqlConverter转换编排"
```

---

### Task 14: MapperXmlParser XML 解析

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/parser/MapperXmlParser.java`
- Test: `src/test/java/com/wwc/dbtransfer/parser/MapperXmlParserTest.java`
- Test resource: `src/test/resources/mapper-samples/UserMapper.xml`

**Interfaces:**
- Produces: `MapperXmlParser`（工具类）
  - `List<SqlSegment> parse(File xml)` —— DOM 解析，提取 `select/insert/update/delete/sql` 标签的 id 与文本内容（含动态标签内嵌文本拼接），返回 SqlSegment 列表
  - `String rewrite(File xml, List<SqlSegment> converted)` —— 将转换后的 SQL 写回对应标签文本，保留 XML 结构与动态标签，返回新 XML 字符串

- [ ] **Step 1: 创建测试样本 UserMapper.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.test.UserMapper">
    <select id="findById" resultType="User">
        SELECT * FROM user
        <where>
            id = #{id}
        </where>
    </select>
    <insert id="insert">
        INSERT INTO user(name) VALUES(#{name})
    </insert>
</mapper>
```

- [ ] **Step 2: 编写失败测试**

```java
package com.wwc.dbtransfer.parser;

import com.wwc.dbtransfer.model.SqlSegment;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MapperXmlParserTest {

    @Test
    void parse_extracts_segments() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);
        assertThat(segs).hasSize(2);
        assertThat(segs.get(0).getId()).isEqualTo("findById");
        assertThat(segs.get(0).getOriginalSql()).contains("SELECT").contains("#{id}");
        assertThat(segs.get(1).getTag()).isEqualTo("insert");
    }

    @Test
    void rewrite_replaces_sql() throws Exception {
        File f = new File("src/test/resources/mapper-samples/UserMapper.xml");
        List<SqlSegment> segs = MapperXmlParser.parse(f);
        segs.get(0).setConvertedSql("SELECT * FROM \"user\" WHERE id = #{id}");
        String out = MapperXmlParser.rewrite(f, segs);
        assertThat(out).contains("\"user\"");
    }
}
```

- [ ] **Step 3: 实现 MapperXmlParser**

```java
package com.wwc.dbtransfer.parser;

import com.wwc.dbtransfer.model.SqlSegment;
import org.w3c.dom.*;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MyBatis mapper.xml 解析与回写。
 * @author wangwenchang
 */
public final class MapperXmlParser {

    private static final List<String> SQL_TAGS = Arrays.asList("select", "insert", "update", "delete", "sql");

    private MapperXmlParser() {}

    public static List<SqlSegment> parse(File xml) throws Exception {
        Document doc = parseDoc(xml);
        List<SqlSegment> segs = new ArrayList<>();
        NodeList nodes = doc.getDocumentElement().getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && SQL_TAGS.contains(n.getNodeName())) {
                Element el = (Element) n;
                String id = el.getAttribute("id");
                segs.add(new SqlSegment(id, el.getNodeName(), collectText(el)));
            }
        }
        return segs;
    }

    /** 收集元素下所有文本（含动态标签内嵌文本，按原顺序拼接）。 */
    private static String collectText(Element el) {
        StringBuilder sb = new StringBuilder();
        collectTextRec(el, sb);
        return sb.toString().trim();
    }
    private static void collectTextRec(Node node, StringBuilder sb) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node c = children.item(i);
            if (c.getNodeType() == Node.TEXT_NODE) {
                sb.append(c.getTextContent());
            } else if (c.getNodeType() == Node.ELEMENT_NODE) {
                sb.append("\n<").append(c.getNodeName()).append(">");
                collectTextRec(c, sb);
                sb.append("</").append(c.getNodeName()).append(">\n");
            }
        }
    }

    public static String rewrite(File xml, List<SqlSegment> converted) throws Exception {
        Document doc = parseDoc(xml);
        NodeList nodes = doc.getDocumentElement().getChildNodes();
        int idx = 0;
        for (int i = 0; i < nodes.getLength() && idx < converted.size(); i++) {
            Node n = nodes.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE && SQL_TAGS.contains(n.getNodeName())) {
                // 移除原有子节点，写入转换后文本
                while (n.hasChildNodes()) n.removeChild(n.getFirstChild());
                n.appendChild(doc.createTextNode(converted.get(idx).getConvertedSql()));
                idx++;
            }
        }
        return toXmlString(doc);
    }

    private static Document parseDoc(File xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(false);
        DocumentBuilder b = f.newDocumentBuilder();
        return b.parse(xml);
    }

    private static String toXmlString(Document doc) throws Exception {
        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer t = tf.newTransformer();
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        StringWriter sw = new StringWriter();
        t.transform(new DOMSource(doc), new StreamResult(sw));
        return sw.toString();
    }
}
```

> 注意：`rewrite` 简化处理为「整体替换文本」，动态标签会被序列化为文本（因 collectText 已将动态标签序列化）。完整保留动态标签结构需更深实现，作为 v1 的务实折中，转换报告中会标注需人工复核动态标签内的复杂 SQL。实现者保留此行为并在报告说明。

- [ ] **Step 4: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=MapperXmlParserTest test`
Expected: PASS。

- [ ] **Step 5: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/parser/MapperXmlParser.java src/test/java/com/wwc/dbtransfer/parser/MapperXmlParserTest.java src/test/resources/mapper-samples/UserMapper.xml
git commit -m "feat: MapperXmlParser解析与回写"
```

---

### Task 15: TransferService 批量转换编排

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/service/TransferService.java`
- Test: `src/test/java/com/wwc/dbtransfer/service/TransferServiceTest.java`

**Interfaces:**
- Consumes: `SqlConverter`, `MapperXmlParser`.
- Produces: Spring `@Service` `TransferService`：
  - `ConvertReport transfer(File input, File outputDir, DatabaseType source, DatabaseType target)` —— input 为文件或目录；若是目录递归找所有 `*.xml`；逐文件解析→转换→写出到 outputDir 对应路径；汇总为 ConvertReport。
  - `String exportReport(ConvertReport report)` —— 生成 Markdown 报告字符串。

- [ ] **Step 1: 编写失败测试**

```java
package com.wwc.dbtransfer.service;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.ConvertReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class TransferServiceTest {
    @Autowired private TransferService service;

    @Test
    void transfer_single_file(@TempDir File out) throws Exception {
        File src = new File("src/test/resources/mapper-samples/UserMapper.xml");
        ConvertReport report = service.transfer(src, out, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(report.getResults()).hasSize(1);
        assertThat(report.getResults().get(0).getSegments()).hasSize(2);
        File[] outs = out.listFiles();
        assertThat(outs).isNotNull().isNotEmpty();
    }

    @Test
    void export_report_markdown() throws Exception {
        File src = new File("src/test/resources/mapper-samples/UserMapper.xml");
        File out = Files.createTempDirectory("tt").toFile();
        ConvertReport report = service.transfer(src, out, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        String md = service.exportReport(report);
        assertThat(md).contains("转换报告").contains("UserMapper.xml");
    }
}
```

- [ ] **Step 2: 实现 TransferService**

```java
package com.wwc.dbtransfer.service;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.converter.SqlConverter;
import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.model.ConvertResult;
import com.wwc.dbtransfer.model.SqlSegment;
import com.wwc.dbtransfer.parser.MapperXmlParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量转换编排服务。
 * @author wangwenchang
 */
@Service
public class TransferService {

    @Autowired private SqlConverter sqlConverter;

    public ConvertReport transfer(File input, File outputDir, DatabaseType source, DatabaseType target) {
        ConvertReport report = new ConvertReport();
        List<File> xmlFiles = new ArrayList<>();
        collectXml(input, xmlFiles);
        for (File xml : xmlFiles) {
            try {
                List<SqlSegment> segs = MapperXmlParser.parse(xml);
                ConvertResult result = new ConvertResult(xml.getName(), segs);
                for (SqlSegment seg : segs) {
                    SqlSegment.SegStatus st = sqlConverter.convertSegment(seg, source, target);
                    if (st == SqlSegment.SegStatus.FAILED) {
                        result.setStatus(ConvertResult.Status.FAILED);
                        result.setMessage("存在解析失败的SQL");
                    }
                }
                String outXml = MapperXmlParser.rewrite(xml, segs);
                File outFile = new File(outputDir, xml.getName());
                try (FileWriter fw = new FileWriter(outFile, StandardCharsets.UTF_8)) {
                    fw.write(outXml);
                }
                report.addResult(result);
            } catch (Exception e) {
                ConvertResult err = new ConvertResult(xml.getName(), new ArrayList<>());
                err.setStatus(ConvertResult.Status.FAILED);
                err.setMessage(e.getMessage());
                report.addResult(err);
            }
        }
        return report;
    }

    private void collectXml(File f, List<File> out) {
        if (f.isFile() && f.getName().endsWith(".xml")) out.add(f);
        else if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) collectXml(c, out);
        }
    }

    public String exportReport(ConvertReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 转换报告\n\n");
        sb.append(String.format("- 文件总数: %d\n", report.getResults().size()));
        sb.append(String.format("- SQL片段总数: %d\n", report.totalSegments()));
        sb.append(String.format("- 成功: %d, 失败: %d\n\n", report.successCount(), report.failedCount()));
        for (ConvertResult r : report.getResults()) {
            sb.append("## ").append(r.getFileName()).append("  [").append(r.getStatus()).append("]\n");
            if (r.getMessage() != null) sb.append("- ").append(r.getMessage()).append("\n");
            for (SqlSegment s : r.getSegments()) {
                sb.append("- `").append(s.getTag()).append("/").append(s.getId()).append("`\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
```

- [ ] **Step 3: 运行测试确认通过**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=TransferServiceTest test`
Expected: PASS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/service/TransferService.java src/test/java/com/wwc/dbtransfer/service/TransferServiceTest.java
git commit -m "feat: TransferService批量转换编排"
```

---

### Task 16: JavaFX 主界面

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/ui/MainApp.java`
- Create: `src/main/java/com/wwc/dbtransfer/ui/MainController.java`
- Create: `src/main/resources/fxml/main.fxml`
- Modify: `src/main/java/com/wwc/dbtransfer/DbTransferApplication.java`

**Interfaces:**
- Consumes: `TransferService`（通过 Spring context 获取）。
- Produces: JavaFX `Application` 子类 `MainApp`，加载 `main.fxml`，主控制器提供源/目标库下拉、文件/目录选择、输出目录选择、开始转换、预览、导出报告按钮。

- [ ] **Step 1: 创建 main.fxml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<?import javafx.scene.control.*?>
<?import javafx.scene.layout.*?>
<VBox xmlns="http://javafx.com/javafx/8" xmlns:fx="http://javafx.com/fxml/1"
      fx:controller="com.wwc.dbtransfer.ui.MainController" spacing="10" prefWidth="720" prefHeight="520">
    <Label text="数据库 SQL 转换工具" style="-fx-font-size:18; -fx-font-weight:bold;"/>
    <HBox spacing="10" alignment="CENTER_LEFT">
        <Label text="源数据库:" prefWidth="90"/>
        <ComboBox fx:id="sourceDb" prefWidth="180"/>
        <Label text="目标数据库:" prefWidth="90"/>
        <ComboBox fx:id="targetDb" prefWidth="180"/>
    </HBox>
    <HBox spacing="10" alignment="CENTER_LEFT">
        <Label text="待转换:" prefWidth="90"/>
        <TextField fx:id="inputPath" prefWidth="460"/>
        <Button text="选择文件" onAction="#chooseFile"/>
        <Button text="选择目录" onAction="#chooseDir"/>
    </HBox>
    <HBox spacing="10" alignment="CENTER_LEFT">
        <Label text="输出目录:" prefWidth="90"/>
        <TextField fx:id="outputPath" prefWidth="460"/>
        <Button text="选择目录" onAction="#chooseOutputDir"/>
    </HBox>
    <Button text="开始转换" onAction="#doConvert" style="-fx-font-size:14;"/>
    <Label text="转换日志:" style="-fx-font-weight:bold;"/>
    <TextArea fx:id="logArea" prefHeight="220"/>
    <HBox spacing="10">
        <Button text="预览对比" onAction="#showPreview"/>
        <Button text="导出转换报告" onAction="#exportReport"/>
    </HBox>
</VBox>
```

- [ ] **Step 2: 实现 MainController**

```java
package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.DbTransferApplication;
import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.service.TransferService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;

/**
 * 主界面控制器。
 * @author wangwenchang
 */
public class MainController {

    @FXML private ComboBox<DatabaseType> sourceDb;
    @FXML private ComboBox<DatabaseType> targetDb;
    @FXML private TextField inputPath;
    @FXML private TextField outputPath;
    @FXML private TextArea logArea;

    private ConvertReport lastReport;

    @FXML
    public void initialize() {
        sourceDb.setItems(FXCollections.observableArrayList(DatabaseType.values()));
        targetDb.setItems(FXCollections.observableArrayList(DatabaseType.values()));
        sourceDb.getSelectionModel().select(DatabaseType.MYSQL);
        targetDb.getSelectionModel().select(DatabaseType.POSTGRESQL);
    }

    @FXML
    public void chooseFile() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML", "*.xml"));
        File f = fc.showOpenDialog(inputPath.getScene().getWindow());
        if (f != null) inputPath.setText(f.getAbsolutePath());
    }

    @FXML
    public void chooseDir() {
        DirectoryChooser dc = new DirectoryChooser();
        File f = dc.showDialog(inputPath.getScene().getWindow());
        if (f != null) inputPath.setText(f.getAbsolutePath());
    }

    @FXML
    public void chooseOutputDir() {
        DirectoryChooser dc = new DirectoryChooser();
        File f = dc.showDialog(outputPath.getScene().getWindow());
        if (f != null) outputPath.setText(f.getAbsolutePath());
    }

    @FXML
    public void doConvert() {
        File input = new File(inputPath.getText());
        File output = new File(outputPath.getText());
        if (!input.exists() || !output.exists()) {
            log("输入或输出路径无效");
            return;
        }
        DatabaseType s = sourceDb.getValue();
        DatabaseType t = targetDb.getValue();
        TransferService service = DbTransferApplication.getSpringContext().getBean(TransferService.class);
        logArea.clear();
        log("开始转换: " + s + " -> " + t);
        lastReport = service.transfer(input, output, s, t);
        for (var r : lastReport.getResults()) {
            log("[" + r.getStatus() + "] " + r.getFileName() + "  片段数=" + r.getSegments().size()
                    + (r.getMessage() != null ? "  " + r.getMessage() : ""));
        }
        log("完成。成功" + lastReport.successCount() + " 失败" + lastReport.failedCount());
    }

    @FXML
    public void showPreview() {
        if (lastReport == null) { log("请先执行转换"); return; }
        PreviewController.open(lastReport);
    }

    @FXML
    public void exportReport() {
        if (lastReport == null) { log("请先执行转换"); return; }
        TransferService service = DbTransferApplication.getSpringContext().getBean(TransferService.class);
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("转换报告.md");
        File f = fc.showSaveDialog(logArea.getScene().getWindow());
        if (f != null) {
            try (FileWriter fw = new FileWriter(f, StandardCharsets.UTF_8)) {
                fw.write(service.exportReport(lastReport));
                log("报告已导出: " + f.getAbsolutePath());
            } catch (Exception e) {
                log("导出失败: " + e.getMessage());
            }
        }
    }

    private void log(String msg) {
        logArea.appendText(msg + "\n");
    }
}
```

- [ ] **Step 3: 实现 MainApp**

```java
package com.wwc.dbtransfer.ui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX 主应用入口。
 * @author wangwenchang
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/main.fxml"));
        stage.setTitle("数据库 SQL 转换工具");
        stage.setScene(new Scene(root));
        stage.show();
    }
}
```

- [ ] **Step 4: 修改 DbTransferApplication 启动 JavaFX**

```java
package com.wwc.dbtransfer;

import com.wwc.dbtransfer.ui.MainApp;
import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * 数据库 SQL 转换工具启动类。
 * @author wangwenchang
 */
@SpringBootApplication
public class DbTransferApplication {

    private static ConfigurableApplicationContext springContext;

    public static void main(String[] args) {
        springContext = org.springframework.boot.SpringApplication.run(DbTransferApplication.class, args);
        Application.launch(MainApp.class, args);
    }

    public static ConfigurableApplicationContext getSpringContext() {
        return springContext;
    }
}
```

- [ ] **Step 5: 编译验证**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean compile`
Expected: BUILD SUCCESS。

- [ ] **Step 6: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/ui/ src/main/resources/fxml/main.fxml src/main/java/com/wwc/dbtransfer/DbTransferApplication.java
git commit -m "feat: JavaFX主界面"
```

---

### Task 17: 预览对比窗口

**Files:**
- Create: `src/main/java/com/wwc/dbtransfer/ui/PreviewController.java`
- Create: `src/main/resources/fxml/preview.fxml`

**Interfaces:**
- Consumes: `ConvertReport`（传入）。
- Produces: `PreviewController.open(ConvertReport)` 打开新窗口，左右分栏显示原始/转换后 SQL。

- [ ] **Step 1: 创建 preview.fxml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<?import javafx.scene.control.*?>
<?import javafx.scene.layout.*?>
<VBox xmlns="http://javafx.com/javafx/8" xmlns:fx="http://javafx.com/fxml/1"
      fx:controller="com.wwc.dbtransfer.ui.PreviewController" spacing="8" prefWidth="900" prefHeight="560">
    <Label text="SQL 转换对比预览" style="-fx-font-size:16; -fx-font-weight:bold;"/>
    <ComboBox fx:id="fileSelector" onAction="#onFileChange" prefWidth="300"/>
    <HBox spacing="8" VBox.vgrow="ALWAYS">
        <VBox spacing="4" HBox.hgrow="ALWAYS">
            <Label text="原始 SQL"/>
            <TextArea fx:id="originalArea" HBox.hgrow="ALWAYS" VBox.vgrow="ALWAYS" wrapText="true"/>
        </VBox>
        <VBox spacing="4" HBox.hgrow="ALWAYS">
            <Label text="转换后 SQL"/>
            <TextArea fx:id="convertedArea" HBox.hgrow="ALWAYS" VBox.vgrow="ALWAYS" wrapText="true"/>
        </VBox>
    </HBox>
</VBox>
```

- [ ] **Step 2: 实现 PreviewController**

```java
package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.model.ConvertResult;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

import java.util.List;

/**
 * 预览对比控制器。
 * @author wangwenchang
 */
public class PreviewController {

    @FXML private ComboBox<String> fileSelector;
    @FXML private TextArea originalArea;
    @FXML private TextArea convertedArea;

    private ConvertReport report;

    public static void open(ConvertReport report) {
        try {
            FXMLLoader loader = new FXMLLoader(PreviewController.class.getResource("/fxml/preview.fxml"));
            Parent root = loader.load();
            PreviewController c = loader.getController();
            c.init(report);
            Stage stage = new Stage();
            stage.setTitle("预览对比");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void init(ConvertReport report) {
        this.report = report;
        fileSelector.setItems(FXCollections.observableArrayList(
                report.getResults().stream().map(ConvertResult::getFileName).toArray(String[]::new)));
        if (!report.getResults().isEmpty()) {
            fileSelector.getSelectionModel().select(0);
            onFileChange();
        }
    }

    @FXML
    public void onFileChange() {
        String name = fileSelector.getValue();
        if (name == null) return;
        ConvertResult r = report.getResults().stream().filter(x -> x.getFileName().equals(name)).findFirst().orElse(null);
        if (r == null) return;
        StringBuilder orig = new StringBuilder();
        StringBuilder conv = new StringBuilder();
        for (var s : r.getSegments()) {
            orig.append("-- ").append(s.getTag()).append("/").append(s.getId()).append("\n")
               .append(s.getOriginalSql()).append("\n\n");
            conv.append("-- ").append(s.getTag()).append("/").append(s.getId()).append("\n")
               .append(s.getConvertedSql()).append("\n\n");
        }
        originalArea.setText(orig.toString());
        convertedArea.setText(conv.toString());
    }
}
```

- [ ] **Step 3: 编译验证**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean compile`
Expected: BUILD SUCCESS。

- [ ] **Step 4: Commit**

```bash
git add src/main/java/com/wwc/dbtransfer/ui/PreviewController.java src/main/resources/fxml/preview.fxml
git commit -m "feat: 预览对比窗口"
```

---

### Task 18: 全量构建与集成验证

**Files:**
- 无新增，验证整体。

- [ ] **Step 1: 运行全部测试**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean test`
Expected: 全部 PASS。

- [ ] **Step 2: 打包 fat jar**

Run: `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean package -DskipTests`
Expected: `target/database-transfer-1.0.0.jar` 生成。

- [ ] **Step 3: 启动验证（需图形环境）**

Run: `java -jar target/database-transfer-1.0.0.jar`
Expected: SpringBoot 启动日志后弹出 JavaFX 主窗口。

- [ ] **Step 4: Commit（如有调整）**

```bash
git add -A
git commit -m "chore: 全量构建验证"
```

---

## Self-Review 小结

- **Spec 覆盖**：5 库互转（Task 2+5）、数据类型/函数/分页/序列/保留字转换（Task 9-12）、配置驱动（Task 4-5）、AST 解析（Task 6）、mapper.xml 处理+占位符（Task 7+14）、JavaFX GUI 主界面+预览+报告导出（Task 16-17）、错误分级（Task 13/15 FAILED 处理）、测试矩阵（各 Converter 单测）。覆盖完整。
- **占位符**：Task 12 KeywordConverter 末尾的静态占位块已在注释中标明需删除，实现者按说明清理；其余无 TBD/TODO。
- **类型一致性**：`SqlSegment.SegStatus` 在 Task 8 补加、Task 13 使用；`ConvertResult.Status` 枚举值 SUCCESS/PARTIAL/FAILED 贯穿；`RuleConfigLoader` 方法签名在 Task 4 定义后被各 Converter 一致使用。
