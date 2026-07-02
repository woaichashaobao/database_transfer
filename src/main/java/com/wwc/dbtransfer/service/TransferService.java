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
import java.io.IOException;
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
        validateOutputDirectory(input, outputDir);
        ConvertReport report = new ConvertReport();
        List<File> xmlFiles = new ArrayList<>();
        collectXml(input, xmlFiles);
        for (File xml : xmlFiles) {
            try {
                List<SqlSegment> segs = MapperXmlParser.parse(xml);
                ConvertResult result = new ConvertResult(xml.getName(), segs);
                List<SqlSegment> successSegs = new ArrayList<>();
                for (SqlSegment seg : segs) {
                    SqlSegment.SegStatus st = sqlConverter.convertSegment(seg, source, target);
                    if (st == SqlSegment.SegStatus.SUCCESS) {
                        successSegs.add(seg);
                    } else if (st == SqlSegment.SegStatus.FAILED) {
                        result.setStatus(ConvertResult.Status.FAILED);
                        result.setMessage("存在解析失败的SQL");
                    }
                }
                String outXml = MapperXmlParser.rewrite(xml, successSegs);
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

    private void validateOutputDirectory(File input, File outputDir) {
        try {
            File canonicalInput = input.getCanonicalFile();
            File canonicalOutput = outputDir.getCanonicalFile();
            if (canonicalInput.equals(canonicalOutput)
                    || isAncestor(canonicalOutput, canonicalInput)
                    || isAncestor(canonicalInput, canonicalOutput)) {
                throw new IllegalArgumentException("输出目录不能与输入路径相同或位于其下，避免覆盖源文件");
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("检查输入输出路径失败", e);
        }
    }

    private boolean isAncestor(File possibleAncestor, File child) {
        File current = child;
        while (current != null) {
            if (possibleAncestor.equals(current)) {
                return true;
            }
            current = current.getParentFile();
        }
        return false;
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
