# 数据库 SQL 转换工具 - 设计文档

> 作者: wangwenchang
> 日期: 2026-07-02

## 1. 项目概述与目标

在项目迁移过程中，数据库技术选型发生变更，需要将旧项目 MyBatis `mapper.xml` 中的 SQL 语句从一种数据库语法批量转换为另一种数据库语法。

本工具是一个 **JavaFX 桌面小工具**，用于完成上述转换工作。

### 支持互转的 5 种数据库

- MySQL
- PostgreSQL
- Oracle
- 达梦 (DM)
- openGauss

### 核心原则

- **精准**：基于 AST 解析（阿里 Druid SQL Parser），而非简单的字符串替换
- **可扩展**：函数 / 数据类型映射规则走配置文件，改规则不用改代码

## 2. 技术栈

| 项目 | 选型 | 说明 |
|---|---|---|
| JDK | JDK 8 | 自带 JavaFX（`javafx.*` 包），无需额外 SDK |
| 构建 | Maven 3.9.3 | 本机安装地址 `D:\enviroment\maven\apache-maven-3.9.3` |
| 本地仓库 | `D:\enviroment\repository` | Maven 本地仓库 |
| 框架 | Spring Boot 2.7.x | 最后支持 JDK 8 的版本，管理依赖注入与配置加载，非 Web |
| SQL 解析 | 阿里 Druid SQL Parser | AST 解析，对国产库（达梦/openGauss）支持好 |
| 界面 | JavaFX 8（JDK 自带） | 现代化 GUI |
| 打包 | maven-shade-plugin | 打成可执行 fat jar |

## 3. 模块架构

```
database_transfer/
├── pom.xml
├── src/main/java/com/wwc/dbtransfer/
│   ├── DbTransferApplication.java       # SpringBoot 启动类 + JavaFX 入口
│   ├── config/                          # 配置加载
│   │   ├── DatabaseType.java            # 枚举：5种数据库
│   │   └── RuleConfigLoader.java        # 加载转换规则配置
│   ├── parser/                          # SQL 解析层
│   │   ├── SqlAstParser.java            # 基于 Druid 的 AST 解析
│   │   └── MapperXmlParser.java         # 解析 mapper.xml，提取 SQL 片段
│   ├── converter/                       # 转换核心
│   │   ├── SqlConverter.java            # 转换入口
│   │   ├── DataTypeConverter.java       # 数据类型转换（AST + 配置）
│   │   ├── FunctionConverter.java       # 函数转换（配置驱动）
│   │   ├── PaginationConverter.java     # 分页语法转换（AST）
│   │   ├── SequenceConverter.java       # 序列/自增转换（AST）
│   │   └── KeywordConverter.java        # 关键字/保留字处理
│   ├── model/                           # 数据模型
│   │   ├── ConvertResult.java           # 单条 SQL 转换结果
│   │   ├── ConvertReport.java           # 整体转换报告
│   │   └── SqlSegment.java              # XML 中的 SQL 片段
│   ├── service/                         # 业务编排
│   │   └── TransferService.java         # 批量转换编排
│   └── ui/                              # JavaFX 界面
│       ├── MainController.java          # 主界面控制器
│       └── PreviewController.java       # 对比预览界面
├── src/main/resources/
│   ├── rules/                           # 转换规则配置（YAML）
│   │   ├── datatypes-mysql.yaml         # 各库数据类型映射
│   │   ├── functions-mysql.yaml         # 各库函数映射
│   │   └── keywords.yaml                # 各库保留字
│   ├── fxml/
│   │   └── main.fxml                    # 界面布局
│   └── application.yml
```

### 模块边界

- `parser` 层只负责解析，不转换
- `converter` 层每个类职责单一，可独立测试
- `service` 层编排，不碰解析/转换细节
- `ui` 层只做交互，业务全在 service

## 4. 转换规则设计（配置文件驱动）

转换规则用 **YAML 配置文件**管理，分三类。改规则不用改代码。

### ① 数据类型映射 `rules/datatypes-<db>.yaml`

每种数据库定义一个文件，描述「本库类型 → 其他库类型」的映射：

```yaml
# datatypes-mysql.yaml
database: mysql
mappings:
  to-postgresql:
    TINYINT: SMALLINT
    INT: INTEGER
    BIGINT: BIGINT
    DATETIME: TIMESTAMP
    TEXT: TEXT
  to-oracle:
    INT: NUMBER(10)
    DATETIME: DATE
    TEXT: CLOB
  to-dm:
    INT: INT
    DATETIME: TIMESTAMP
  to-opengauss:
    INT: INTEGER
    DATETIME: TIMESTAMP
```

### ② 函数映射 `rules/functions-<db>.yaml`

```yaml
# functions-mysql.yaml
database: mysql
mappings:
  to-postgresql:
    NOW(): CURRENT_TIMESTAMP
    IFNULL(a,b): COALESCE(a,b)
    DATE_FORMAT(d,f): TO_CHAR(d,f)
    LIMIT: LIMIT              # 相同，原样
  to-oracle:
    NOW(): SYSDATE
    IFNULL(a,b): NVL(a,b)
    LIMIT?: ROWNUM            # 走 AST 分页处理
```

### ③ 保留字 `rules/keywords.yaml`

```yaml
mysql: [ADD, ALL, ALTER, ...]
postgresql: [ALL, ANALYSE, ...]
oracle: [ACCESS, ADD, ...]
dm: [...]
opengauss: [...]
```

### 规则加载机制

启动时由 `RuleConfigLoader` 一次性加载到内存，构建 `Map<源库, Map<目标库, 规则表>>` 索引，转换时 O(1) 查找。

## 5. AST 转换策略（Druid SQL Parser）

并非所有转换都能靠映射表，复杂语法走 AST。

| 转换类型 | 策略 |
|---|---|
| 数据类型 | AST `SQLDataType` 节点 → 查映射表替换 |
| 函数 | AST `SQLMethodInvokeExpr` 节点 → 查映射表，参数需递归转换 |
| 分页 | 识别 `LIMIT/OFFSET`、`ROWNUM`、`ROW_NUMBER() OVER`，按目标库重写（Oracle 用 `ROWNUM<=?`，PG/openGauss 用 `LIMIT ? OFFSET ?`，达梦兼容两种） |
| 序列/自增 | `AUTO_INCREMENT` → PG `SERIAL`、Oracle 序列、达梦 `IDENTITY` |
| 保留字 | 输出时检测标识符是否为目标库保留字，是则加引号转义 |

### Druid 用法

用对应方言的 `SQLStatementParser`（如 `MySqlStatementParser`、`OracleStatementParser`）解析，转换后用对应方言的 `SQLOutputVisitor` 输出。Druid 内置达梦（`DmStatementParser`）和 openGauss（基于 PG）支持。

### mapper.xml 处理

- `MapperXmlParser` 用 DOM 解析 XML，提取 `<select>/<insert>/<update>/<delete>` 及 `<sql>` 片段中的 SQL 文本
- 对每段 SQL 调 Druid 解析→转换→回写
- 保留 XML 结构、MyBatis 动态标签（`<if>/<foreach>/<where>` 等）不动，只转换标签内的 SQL 文本
- MyBatis `#{}`、`${}` 占位符需特殊处理：转换前用占位符替换，转换后还原，避免 Druid 解析报错

## 6. GUI 交互流程（JavaFX）

### 主界面布局（`main.fxml`）

```
┌─────────────────────────────────────────────┐
│  数据库 SQL 转换工具                          │
├─────────────────────────────────────────────┤
│ 源数据库:   [MySQL      ▼]                   │
│ 目标数据库: [PostgreSQL ▼]                   │
│ 待转换文件: [................] [选择文件]    │
│            (或) [................] [选择目录]│
│ 输出目录:   [................] [选择目录]    │
├─────────────────────────────────────────────┤
│           [   开始转换   ]                    │
├─────────────────────────────────────────────┤
│ 转换日志:                                    │
│ ✓ UserMapper.xml        3 条 SQL 转换成功    │
│ ⚠ OrderMapper.xml       1 条 SQL 部分转换    │
│ ✗ LogMapper.xml         解析失败             │
├─────────────────────────────────────────────┤
│ [预览对比]  [导出转换报告]                    │
└─────────────────────────────────────────────┘
```

### 功能 A - 在线预览对比

- 点击「预览对比」打开新窗口
- 左右分栏：左侧原始 SQL，右侧转换后 SQL，逐条对照
- 不可转换的部分用红色高亮标注，提示需人工处理

### 功能 C - 转换报告导出

- 生成 Markdown 报告（`转换报告_时间戳.md`）
- 内容含：文件名、SQL 条数、成功/部分/失败统计、失败详情（原因 + 原 SQL）

## 7. 错误处理与测试

### 错误分级处理

- **解析失败**：记录到报告，原 SQL 保留不转换，不中断整体流程
- **部分转换**：能转的转，不能转的标记 `// TODO: 需人工确认` 注释
- **配置缺失**：找不到某类型/函数的映射规则时，保留原样并记录警告

### 测试策略

- 每种 `Converter` 单元测试：给定源 SQL + 源/目标库，断言转换后 SQL
- `RuleConfigLoader` 测试：配置文件加载正确性
- 准备典型 mapper.xml 样本作为集成测试用例
- 用 5×5 转换矩阵覆盖（25 种源→目标组合，排除自转）
