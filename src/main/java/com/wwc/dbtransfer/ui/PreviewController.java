package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.model.ConvertResult;
import com.wwc.dbtransfer.model.SqlSegment;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.stage.Stage;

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
        if (name == null) {
            return;
        }
        ConvertResult r = report.getResults().stream()
                .filter(x -> x.getFileName().equals(name))
                .findFirst()
                .orElse(null);
        if (r == null) {
            return;
        }
        StringBuilder orig = new StringBuilder();
        StringBuilder conv = new StringBuilder();
        for (SqlSegment s : r.getSegments()) {
            orig.append("-- ").append(s.getTag()).append("/").append(s.getId()).append("\n")
                    .append(s.getOriginalSql()).append("\n\n");
            conv.append("-- ").append(s.getTag()).append("/").append(s.getId()).append("\n")
                    .append(s.getConvertedSql()).append("\n\n");
        }
        originalArea.setText(orig.toString());
        convertedArea.setText(conv.toString());
    }
}
