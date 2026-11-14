package dbms.parser;

import java.util.List;

public class SelectStatement extends Statement {
    public final String tableName;
    public final List<String> columns;
    public final WhereClause whereClause;

    public SelectStatement(String tableName, List<String> columns, WhereClause whereClause) {
        this.tableName = tableName;
        this.columns = columns;
        this.whereClause = whereClause;
    }

    @Override
    public String getType() { return "SELECT"; }

    public List<String> getSelectColumns() { return columns; }
    public String getTableName() { return tableName; }

    public static class WhereClause {
        public final String column;
        public final String operator;
        public final String value;

        public WhereClause(String column, String operator, String value) {
            this.column = column;
            this.operator = operator;
            this.value = value;
        }
    }
}
