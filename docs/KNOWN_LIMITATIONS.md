# 已知限制（v1）

> 作者: wangwenchang
> 日期: 2026-07-02

本工具为数据库迁移场景的 SQL 转换小工具，v1 采用「配置驱动映射 + AST 解析」混合策略。以下为已知的范围限制，使用时请知悉，复杂场景需人工复核。

## 1. MyBatis 动态标签（v1 折中）

`<if>` / `<where>` / `<foreach>` / `<choose>` 等动态标签会被**文本化**后参与转换：
- 含动态标签的 SQL 片段，Druid 解析可能失败（标签字符非合法 SQL）。解析失败的片段会标记为 FAILED，**原样保留不转换、不破坏 XML 结构**（已修复，见 SqlConverter FAILED 分支）。
- `rewrite` 只回写 `convertedSql != null`（即转换成功）的片段，FAILED 片段保留原始标签结构。

**建议**：含复杂动态标签的 mapper，转换后务必在预览窗口人工核对，动态标签内的 SQL 可能未转换。

## 2. 分页转换局限（PaginationConverter）

- **参数化分页**：`LIMIT #{pageSize}` 在占位符 mask 后变为 token，当前正则仅匹配数字字面量，**参数化分页不会被转换**。生产分页多用参数化，请人工处理。
- **Oracle 三层包装分页**：`SELECT * FROM (SELECT ROWNUM rn, ... WHERE ROWNUM <= n) WHERE rn > m` 的 Oracle→其他库方向，当前仅处理内层 `WHERE ROWNUM <= n`，外层 `rn > m` 与 `ROWNUM rn` 列别名可能残留，需人工复核。
- 简单 `LIMIT n` / `LIMIT n OFFSET m` / `WHERE ROWNUM <= n` 可正常转换。

## 3. 函数嵌套参数（FunctionConverter）

正则 `([^)]*)` 在第一个 `)` 截断，**嵌套函数参数会被截断**，如 `DATE_FORMAT(NOW(), '%Y')` → `TO_CHAR(NOW(, '%Y')`（语法错误）。嵌套函数场景需人工复核。

## 4. 保留字转义（KeywordConverter）

- 仅处理 `SELECT` 列列表与 `FROM` 表名中的保留字加引号。
- **字符串字面量内的保留字可能被误加引号**，如 `SELECT 'DESC' AS label`。
- `FROM schema.table` 只捕获 schema 部分，多表/JOIN 不完全支持。

## 5. 其它

- `ConvertResult.Status.PARTIAL` 已定义但当前未使用（v1 仅 SUCCESS/FAILED 两态）。
- 数据类型映射对含精度类型（如 `NUMBER(10)`）按整体匹配，已修复边界问题。
- 转换为 v1 务实实现，**强烈建议每次转换后使用「预览对比」窗口核对，导出转换报告定位 FAILED 片段**。

## 已修复的关键问题

- DataTypeConverter 含括号类型正则边界（NUMBER(10)）
- MapperXmlParser XXE/DTD 外部实体防护 + rewrite 按 id/tag 定位
- 输入输出同目录覆盖源文件防护
- 解析失败时不破坏 XML 结构（FAILED 片段保留原文）
- BIGINT AUTO_INCREMENT → BIGSERIAL（区分精度）
- AUTO_INCREMENT 替换加词边界（防字符串字面量误替换）
- mapDataType/mapFunction 入参判空
- SqlAstParser DbType.valueOf 异常包装
