# Task 17 报告：预览对比窗口

状态：DONE

## 完成内容
- 创建 `src/main/resources/fxml/preview.fxml`，包含文件选择 ComboBox，以及原始 SQL / 转换后 SQL 左右对比 TextArea。
- 替换 `src/main/java/com/wwc/dbtransfer/ui/PreviewController.java` 占位实现，完成 `open(ConvertReport)`、`init(ConvertReport)`、`onFileChange()`。
- 按 JDK 8 约束将 brief 示例中的 `var` 循环变量改为 `SqlSegment` 显式类型，保持功能行为一致。
- 补充 `src/test/java/com/wwc/dbtransfer/ui/MainAppTest.java` 中 preview fxml 与控制器契约验证。

## 验证
- RED：`D:/enviroment/maven/apache-maven-3.9.3/bin/mvn -q -Dtest=com.wwc.dbtransfer.ui.MainAppTest test`，失败原因符合预期：`preview.fxml` 缺失，`PreviewController.init(ConvertReport)` 缺失。
- GREEN：`D:/enviroment/maven/apache-maven-3.9.3/bin/mvn -q -Dtest=com.wwc.dbtransfer.ui.MainAppTest test`，退出码 0。
- 编译：`D:/enviroment/maven/apache-maven-3.9.3/bin/mvn -q clean compile`，退出码 0。

## 说明
- 当前环境未提供 JavaFX GUI 专用 verifier skill；已通过 FXML 资源契约测试与 Maven 编译验证覆盖本任务核心要求。
