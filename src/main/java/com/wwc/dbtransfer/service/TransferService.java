package com.wwc.dbtransfer.service;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.converter.SqlConverter;
import com.wwc.dbtransfer.model.ConvertReport;
import com.wwc.dbtransfer.model.ConvertResult;
import com.wwc.dbtransfer.model.SqlSegment;
import com.wwc.dbtransfer.parser.MapperXmlParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 批量转换编排服务。
 * @author wangwenchang
 */
@Service
public class TransferService {

    @Autowired private SqlConverter sqlConverter;

    public ConvertReport transfer(File input, File outputDir, DatabaseType source, DatabaseType target) {
        ConvertReport report = new ConvertReport();
        List<File> xmlFiles = new ArrayList<>();
        collectXml(input, xmlFiles);
        for (File xml : xmlFiles) {
            try {
                List<SqlSegment> segs = MapperXmlParser.parse(xml);
                ConvertResult result = new ConvertResult(xml.getName(), segs);
                for (SqlSegment seg : segs) {
                    SqlSegment.SegStatus st = sqlConverter.convertSegment(seg, source, target);
                    if (st == SqlSegment.SegStatus.FAILED) {
                        result.setStatus(ConvertResult.Status.FAILED);
                        result.setMessage("存在解析失败的SQL");
                    }
                }
                String outXml = MapperXmlParser.rewrite(xml, segs);
                File outFile = new File(outputDir, xml.getName());
                Files.write(outFile.toPath(), outXml.getBytes(StandardCharsets.UTF_8));
                report.addResult(result);
            } catch (Exception e) {
                ConvertResult err = new ConvertResult(xml.getName(), new ArrayList<SqlSegment>());
                err.setStatus(ConvertResult.Status.FAILED);
                err.setMessage(e.getMessage());
                report.addResult(err);
            }
        }
        return report;
    }

    private void collectXml(File f, List<File> out) {
        if (f.isFile() && f.getName().endsWith(".xml")) out.add(f);
        else if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) for (File c : children) collectXml(c, out);
        }
    }

    public String exportReport(ConvertReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("# 转换报告\n\n");
        sb.append(String.format("- 文件总数: %d\n", report.getResults().size()));
        sb.append(String.format("- SQL片段总数: %d\n", report.totalSegments()));
        sb.append(String.format("- 成功: %d, 失败: %d\n\n", report.successCount(), report.failedCount()));
        for (ConvertResult r : report.getResults()) {
            sb.append("## ").append(r.getFileName()).append("  [").append(r.getStatus()).append("]\n");
            if (r.getMessage() != null) sb.append("- ").append(r.getMessage()).append("\n");
            for (SqlSegment s : r.getSegments()) {
                sb.append("- `").append(s.getTag()).append("/").append(s.getId()).append("`\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
