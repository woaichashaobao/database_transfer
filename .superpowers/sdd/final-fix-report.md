# 最终审查问题修复报告

## 修复清单

1. C4：解析失败时不破坏 XML 结构
   - `SqlConverter.convertSegment` 解析失败时不再写入 `convertedSql`，仅返回 `FAILED` 并在 `SqlSegment.failureReason` 记录失败原因。
   - `TransferService.transfer` 仅将 `SegStatus.SUCCESS` 的 SQL 片段传给 `MapperXmlParser.rewrite`。
   - `MapperXmlParser.rewrite` 跳过 `convertedSql == null` 的片段，保留原 XML 动态标签结构。

2. C3：输入输出同目录覆盖源文件防护
   - `TransferService.transfer` 入口使用 canonical path 校验输入与输出路径。
   - 输入路径与输出目录相同、输出目录为输入路径祖先、输出目录位于输入目录下时抛出：`输出目录不能与输入路径相同或位于其下，避免覆盖源文件`。

3. I7：规则映射入参判空
   - `RuleConfigLoader.mapDataType` 对 `sourceType == null` 返回 `null`。
   - `RuleConfigLoader.mapFunction` 对 `sourceFunc == null` 返回 `null`。

4. I3：DbType.valueOf 异常包装
   - `SqlAstParser.toSqlString` 对 `DbType.valueOf`/输出异常统一包装为 `SqlParseException`。
   - openGauss 仍按 `postgresql` 输出方言映射。

5. I2/I4：自增序列转换修复
   - `SequenceConverter` 将 `BIGINT AUTO_INCREMENT` 转为 `BIGSERIAL`。
   - `INT/INTEGER/SMALLINT/TINYINT AUTO_INCREMENT` 仍转为 `SERIAL`。
   - DM/Oracle 分支增加 `AUTO_INCREMENT` 词边界，避免误替换字符串字面量中的子串。

## 测试与验证

- 相关回归测试先在旧实现下验证失败，修复后通过。
- 全量测试命令：`D:\enviroment\maven\apache-maven-3.9.3\bin\mvn clean test`
- 全量测试结果：`Tests run: 36, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。
- 运行时验证：通过应用 Spring 上下文执行实际转换流程，观察到：
  - 解析失败的动态 `<where>` XML 标签保持原样。
  - `BIGINT AUTO_INCREMENT` 输出为 `BIGSERIAL`。
  - 字符串字面量 `'XAUTO_INCREMENTY'` 未被误替换。
  - 输入输出同目录被拒绝。

## 测试调整说明

- 新增回归用例覆盖 C3/C4/I2/I3/I4/I7。
- 未删除既有断言；恢复并保留了 `export_report_markdown` 原有测试。
