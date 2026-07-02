package com.wwc.dbtransfer.service;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.ConvertReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.nio.file.Files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class TransferServiceTest {
    @Autowired private TransferService service;

    @Test
    void transfer_single_file(@TempDir File out) throws Exception {
        File src = new File("src/test/resources/mapper-samples/UserMapper.xml");
        ConvertReport report = service.transfer(src, out, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        assertThat(report.getResults()).hasSize(1);
        assertThat(report.getResults().get(0).getSegments()).hasSize(2);
        File[] outs = out.listFiles();
        assertThat(outs).isNotNull().isNotEmpty();
    }

    @Test
    void export_report_markdown() throws Exception {
        File src = new File("src/test/resources/mapper-samples/UserMapper.xml");
        File out = Files.createTempDirectory("tt").toFile();
        ConvertReport report = service.transfer(src, out, DatabaseType.MYSQL, DatabaseType.POSTGRESQL);
        String md = service.exportReport(report);
        assertThat(md).contains("转换报告").contains("UserMapper.xml");
    }

    @Test
    void transfer_rejects_output_directory_same_as_input_directory(@TempDir File tempDir) throws Exception {
        File mapper = new File(tempDir, "UnsafeMapper.xml");
        Files.write(mapper.toPath(), ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<mapper namespace=\"com.test.UnsafeMapper\">\n"
                + "    <select id=\"find\">SELECT * FROM user WHERE id = #{id}</select>\n"
                + "</mapper>\n").getBytes());

        assertThatThrownBy(() -> service.transfer(tempDir, tempDir, DatabaseType.MYSQL, DatabaseType.POSTGRESQL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("输出目录不能与输入路径相同或位于其下，避免覆盖源文件");
    }

    @Test
    void transfer_rejects_output_directory_that_is_input_file_parent(@TempDir File tempDir) throws Exception {
        File mapper = new File(tempDir, "UnsafeMapper.xml");
        Files.write(mapper.toPath(), ("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n"
                + "<mapper namespace=\"com.test.UnsafeMapper\">\n"
                + "    <select id=\"find\">SELECT * FROM user WHERE id = #{id}</select>\n"
                + "</mapper>\n").getBytes());

        assertThatThrownBy(() -> service.transfer(mapper, tempDir, DatabaseType.MYSQL, DatabaseType.POSTGRESQL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("输出目录不能与输入路径相同或位于其下，避免覆盖源文件");
    }
}
