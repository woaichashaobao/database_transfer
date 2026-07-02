package com.wwc.dbtransfer.converter;

import com.wwc.dbtransfer.config.DatabaseType;
import com.wwc.dbtransfer.model.SqlSegment;
import com.wwc.dbtransfer.parser.MyBatisPlaceholderReplacer;
import com.wwc.dbtransfer.parser.SqlAstParser;
import com.wwc.dbtransfer.parser.SqlParseException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 单段 SQL 转换编排。
 * @author wangwenchang
 */
@Component
public class SqlConverter {

    @Autowired
    private FunctionConverter functionConverter;

    @Autowired
    private DataTypeConverter dataTypeConverter;

    @Autowired
    private PaginationConverter paginationConverter;

    @Autowired
    private SequenceConverter sequenceConverter;

    @Autowired
    private KeywordConverter keywordConverter;

    public SqlSegment.SegStatus convertSegment(SqlSegment seg, DatabaseType source, DatabaseType target) {
        String sql = seg.getOriginalSql();
        MyBatisPlaceholderReplacer.Result masked = MyBatisPlaceholderReplacer.mask(sql);

        try {
            SqlAstParser.parse(masked.getMasked(), source);
        } catch (SqlParseException e) {
            seg.setFailureReason(e.getMessage());
            return SqlSegment.SegStatus.FAILED;
        }

        String out = masked.getMasked();
        out = functionConverter.convert(out, source, target);
        out = dataTypeConverter.convert(out, source, target);
        out = paginationConverter.convert(out, source, target);
        out = sequenceConverter.convert(out, source, target);
        out = keywordConverter.convert(out, source, target);

        out = MyBatisPlaceholderReplacer.restore(out, masked.getTokenMap());
        seg.setConvertedSql(out);
        return SqlSegment.SegStatus.SUCCESS;
    }
}
