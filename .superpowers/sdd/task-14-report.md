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

## 2026-07-02 修复记录：XXE 防护与 rewrite 定位

### 修复内容

- `MapperXmlParser.parseDoc` 保留 MyBatis mapper 的 `DOCTYPE` 解析能力，不设置 `disallow-doctype-decl=true`。
- 禁用 XML 外部实体与外部 DTD 加载：
  - `http://xml.org/sax/features/external-general-entities=false`
  - `http://xml.org/sax/features/external-parameter-entities=false`
  - `http://apache.org/xml/features/nonvalidating/load-external-dtd=false`
  - `setExpandEntityReferences(false)`
- `MapperXmlParser.rewrite` 改为遍历传入的 `SqlSegment` 列表，并按 `id + tag` 在 mapper 根元素直接子节点中定位目标 SQL 标签后写回，避免 converted 列表重排、缺项或部分传参时写错标签。
- 保持 v1 折中：写回时仍整体替换目标 SQL 标签文本，不恢复动态标签结构。

### 回归测试

- 新增 `parse_allows_doctype_without_expanding_external_entity`：验证带 `DOCTYPE` 的 mapper 可解析，同时外部实体不会被展开到 SQL 文本中。
- 新增 `rewrite_locates_segment_by_id_and_tag_when_converted_list_is_partial`：验证只传入 `insert` 的 `SqlSegment` 时，会按 `id + tag` 写回 `insert` 标签，不会误写第一个 `select` 标签。

### TDD 验证记录

1. RED：执行 `D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -Dtest=MapperXmlParserTest test`
   - 结果：失败，`parse_allows_doctype_without_expanding_external_entity` 暴露外部实体被展开；`rewrite_locates_segment_by_id_and_tag_when_converted_list_is_partial` 暴露部分 converted 列表误写第一个 SQL 标签。
2. GREEN：完成 `parseDoc` 安全配置与 `rewrite` 按 `id + tag` 定位后再次执行同一命令。
   - 结果：`Tests run: 4, Failures: 0, Errors: 0, Skipped: 0`，构建成功。
