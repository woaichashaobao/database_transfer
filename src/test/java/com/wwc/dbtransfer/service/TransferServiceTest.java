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
}
