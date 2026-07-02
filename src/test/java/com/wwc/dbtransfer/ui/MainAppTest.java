package com.wwc.dbtransfer.ui;

import com.wwc.dbtransfer.model.ConvertReport;
import javafx.application.Application;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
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
    void previewController_exposes_placeholder_open_method() {
        PreviewController.open(new ConvertReport());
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
