package com.wwc.dbtransfer.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 整体转换报告。
 * @author wangwenchang
 */
public class ConvertReport {
    private final List<ConvertResult> results = new ArrayList<>();

    public List<ConvertResult> getResults() { return results; }
    public void addResult(ConvertResult r) { results.add(r); }

    public int totalSegments() {
        return results.stream().mapToInt(r -> r.getSegments().size()).sum();
    }
    public int successCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.SUCCESS).count(); }
    public int partialCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.PARTIAL).count(); }
    public int failedCount() { return (int) results.stream().filter(r -> r.getStatus() == ConvertResult.Status.FAILED).count(); }
}
