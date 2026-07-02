package com.wwc.dbtransfer.model;

import java.util.List;

/**
 * 单个 mapper.xml 的转换结果。
 * @author wangwenchang
 */
public class ConvertResult {

    public enum Status { SUCCESS, PARTIAL, FAILED }

    private final String fileName;
    private final List<SqlSegment> segments;
    private Status status = Status.SUCCESS;
    private String message;

    public ConvertResult(String fileName, List<SqlSegment> segments) {
        this.fileName = fileName;
        this.segments = segments;
    }

    public String getFileName() { return fileName; }
    public List<SqlSegment> getSegments() { return segments; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
