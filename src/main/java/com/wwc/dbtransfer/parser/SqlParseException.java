package com.wwc.dbtransfer.parser;

/**
 * SQL 解析异常。
 * @author wangwenchang
 */
public class SqlParseException extends RuntimeException {
    public SqlParseException(String message, Throwable cause) { super(message, cause); }
}
