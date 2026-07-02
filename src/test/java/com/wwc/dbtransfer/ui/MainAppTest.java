package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.model.ConvertReport;
import javafx.application.Application;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * JavaFX 主界面资源测试。
 * @author wangwenchang
 */
class MainAppTest {

    @Test
    void mainApp_extends_javafx_application_and_loads_main_fxml() throws Exception {
        assertThat(Application.class.isAssignableFrom(MainApp.class)).isTrue();

        URL resource = MainApp.class.getResource("/fxml/main.fxml");
        assertThat(resource).isNotNull();
        String fxml = readUtf8(resource);
        assertThat(fxml).contains("fx:controller=\"com.wwc.dbtransfer.ui.MainController\"");
        assertThat(fxml).contains("fx:id=\"sourceDb\"");
        assertThat(fxml).contains("onAction=\"#doConvert\"");
    }

    @Test
    void preview_fxml_defines_file_selector_and_sql_compare_areas() throws Exception {
        URL resource = MainApp.class.getResource("/fxml/preview.fxml");
        assertThat(resource).isNotNull();
        String fxml = readUtf8(resource);
        assertThat(fxml).contains("fx:controller=\"com.wwc.dbtransfer.ui.PreviewController\"");
        assertThat(fxml).contains("fx:id=\"fileSelector\"");
        assertThat(fxml).contains("fx:id=\"originalArea\"");
        assertThat(fxml).contains("fx:id=\"convertedArea\"");
        assertThat(fxml).contains("onAction=\"#onFileChange\"");
        assertThat(fxml).contains("原始 SQL");
        assertThat(fxml).contains("转换后 SQL");
    }

    @Test
    void previewController_exposes_open_init_and_file_change_methods() throws Exception {
        Method open = PreviewController.class.getMethod("open", ConvertReport.class);
        Method init = PreviewController.class.getMethod("init", ConvertReport.class);
        Method onFileChange = PreviewController.class.getMethod("onFileChange");

        assertThat(open).isNotNull();
        assertThat(init).isNotNull();
        assertThat(onFileChange).isNotNull();
    }

    private String readUtf8(URL resource) throws Exception {
        try (InputStream in = resource.openStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
