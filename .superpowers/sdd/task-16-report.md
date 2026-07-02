# Task 16 Report: JavaFX 主界面

状态：DONE

## 已完成

1. 创建 `src/main/resources/fxml/main.fxml`
   - VBox 主布局
   - 源/目标数据库 ComboBox
   - 输入文件/目录选择
   - 输出目录选择
   - 开始转换按钮
   - 转换日志 TextArea
   - 预览对比/导出转换报告按钮

2. 创建 `src/main/java/com/wwc/dbtransfer/ui/MainController.java`
   - 初始化数据库类型下拉框，默认 MYSQL -> POSTGRESQL
   - 文件/目录选择逻辑
   - 调用 `TransferService.transfer(...)` 执行转换
   - 日志输出转换结果
   - 调用 `PreviewController.open(lastReport)` 预览占位入口
   - 调用 `TransferService.exportReport(...)` 导出 UTF-8 Markdown 报告

3. 创建 `src/main/java/com/wwc/dbtransfer/ui/MainApp.java`
   - JavaFX Application 子类
   - 加载 `/fxml/main.fxml`
   - 设置窗口标题并显示主界面

4. 创建 `src/main/java/com/wwc/dbtransfer/ui/PreviewController.java` 占位类
   - 提供 `public static void open(ConvertReport report)`，保障 Task 16 编译通过

5. 修改 `src/main/java/com/wwc/dbtransfer/DbTransferApplication.java`
   - SpringBoot 启动后调用 `Application.launch(MainApp.class, args)` 启动 JavaFX
   - 保留 `getSpringContext()` 供控制器获取 Spring Bean

6. 补充 `src/test/java/com/wwc/dbtransfer/ui/MainAppTest.java`
   - 验证 MainApp 继承 JavaFX Application
   - 验证 main.fxml 资源和关键绑定存在
   - 验证 PreviewController 占位 open 方法可调用

## 验证

- RED：`D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=MainAppTest test`
  - 初始失败，原因：MainApp / PreviewController 尚不存在

- GREEN：`D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q -Dtest=MainAppTest test`
  - 通过

- 指定编译验证：`D:\enviroment\maven\apache-maven-3.9.3\bin\mvn -q clean compile`
  - 通过
  - 当前 JDK 可解析 `javafx.*`，说明本机编译环境包含 JavaFX

## Commit

- feat: JavaFX主界面
