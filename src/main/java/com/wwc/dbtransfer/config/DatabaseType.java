package com.wwc.dbtransfer.config;

/**
 * 支持的数据库类型。
 * @author wangwenchang
 */
public enum DatabaseType {
    MYSQL("MySQL", "mysql"),
    POSTGRESQL("PostgreSQL", "postgresql"),
    ORACLE("Oracle", "oracle"),
    DM("达梦(DM)", "dm"),
    OPENGAUSS("openGauss", "opengauss");

    private final String displayName;
    private final String druidDbType;

    DatabaseType(String displayName, String druidDbType) {
        this.displayName = displayName;
        this.druidDbType = druidDbType;
    }

    public String displayName() { return displayName; }
    /** Druid SQLUtils 识别的 dbType 字符串；openGauss 复用 postgresql 解析器，但输出按 opengauss。 */
    public String getDruidDbType() { return druidDbType; }
}
