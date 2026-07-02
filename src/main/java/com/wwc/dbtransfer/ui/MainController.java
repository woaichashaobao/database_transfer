package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.DbTransferApplication;
import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.model.ConvertResult;
import com.wwc.dbtransfer.service.TransferService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.OutputStreamWriter;
import java.io.FileOutputStream;
import java.io.Writer;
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
        if (f != null) {
            inputPath.setText(f.getAbsolutePath());
        }
    }

    @FXML
    public void chooseDir() {
        DirectoryChooser dc = new DirectoryChooser();
        File f = dc.showDialog(inputPath.getScene().getWindow());
        if (f != null) {
            inputPath.setText(f.getAbsolutePath());
        }
    }

    @FXML
    public void chooseOutputDir() {
        DirectoryChooser dc = new DirectoryChooser();
        File f = dc.showDialog(outputPath.getScene().getWindow());
        if (f != null) {
            outputPath.setText(f.getAbsolutePath());
        }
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
        for (ConvertResult r : lastReport.getResults()) {
            log("[" + r.getStatus() + "] " + r.getFileName() + "  片段数=" + r.getSegments().size()
                    + (r.getMessage() != null ? "  " + r.getMessage() : ""));
        }
        log("完成。成功" + lastReport.successCount() + " 失败" + lastReport.failedCount());
    }

    @FXML
    public void showPreview() {
        if (lastReport == null) {
            log("请先执行转换");
            return;
        }
        PreviewController.open(lastReport);
    }

    @FXML
    public void exportReport() {
        if (lastReport == null) {
            log("请先执行转换");
            return;
        }
        TransferService service = DbTransferApplication.getSpringContext().getBean(TransferService.class);
        FileChooser fc = new FileChooser();
        fc.setInitialFileName("转换报告.md");
        File f = fc.showSaveDialog(logArea.getScene().getWindow());
        if (f != null) {
            try (Writer fw = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8)) {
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
