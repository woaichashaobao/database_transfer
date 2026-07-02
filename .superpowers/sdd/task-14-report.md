# Task 14 Report: MapperXmlParser XML 解析

## 实现内容

- 新增 `src/main/java/com/wwc/dbtransfer/parser/MapperXmlParser.java`
  - `parse(File xml)`：DOM 解析 mapper.xml，提取 `select/insert/update/delete/sql` 标签为 `SqlSegment`。
  - `collectText`：递归收集文本节点，并把动态标签按原顺序拼接进 SQL 文本。
  - `rewrite(File xml, List<SqlSegment>)`：按 SQL 标签顺序写回转换后 SQL，返回 XML 字符串。
- 新增测试样本 `src/test/resources/mapper-samples/UserMapper.xml`
- 新增测试 `src/test/java/com/wwc/dbtransfer/parser/MapperXmlParserTest.java`
  - `parse_extracts_segments`
  - `rewrite_replaces_sql`

## TDD 记录

1. RED：先创建样本 XML 与测试，执行：
   `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=MapperXmlParserTest test`
   - 结果：失败，原因是 `MapperXmlParser` 类不存在，符合预期。
2. GREEN：实现 `MapperXmlParser` 后执行同一命令。
   - 初次发现 `rewrite` 对未设置 `convertedSql` 的 segment 创建 null 文本节点，导致 Transformer NPE。
   - 根因修复：未设置 `convertedSql` 时回退使用 `originalSql`。
3. 验证：执行完整测试套件：
   `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q test`
   - 结果：通过。

## 行为说明

`rewrite` 按 brief 中 v1 折中实现：对目标 SQL 标签整体替换为文本节点。对于含 `<where>` 等动态标签的 SQL，回写后的动态标签结构不会被深度保留，复杂动态 SQL 需人工复核。
