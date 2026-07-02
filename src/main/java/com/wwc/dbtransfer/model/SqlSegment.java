package com.wwc.dbtransfer.model;

/**
 * mapper.xml 中的一段 SQL。
 * @author wangwenchang
 */
public class SqlSegment {
    /**
     * 段级转换结果状态。
     * 在 SqlSegment 中补加 SegStatus 枚举，供 Task 13（SqlConverter）使用。
     */
    public enum SegStatus { SUCCESS, FAILED }

    private final String id;
    private final String tag;
    private final String originalSql;
    private String convertedSql;
    private String failureReason;

    public SqlSegment(String id, String tag, String originalSql) {
        this.id = id;
        this.tag = tag;
        this.originalSql = originalSql;
    }

    public String getId() { return id; }
    public String getTag() { return tag; }
    public String getOriginalSql() { return originalSql; }
    public String getConvertedSql() { return convertedSql; }
    public void setConvertedSql(String convertedSql) { this.convertedSql = convertedSql; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
