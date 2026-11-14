package dbms.parser;

public class DeleteStatement extends Statement {
    public final String tableName;
    public final SelectStatement.WhereClause whereClause;

    public DeleteStatement(String tableName, SelectStatement.WhereClause whereClause) {
        this.tableName = tableName;
        this.whereClause = whereClause;
    }

    @Override
    public String getType() { return "DELETE"; }
}
